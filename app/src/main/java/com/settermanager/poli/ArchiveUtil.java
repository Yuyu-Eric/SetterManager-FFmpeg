package com.settermanager.poli;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.zip.GZIPInputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;

/**
 * 普通版压缩包支持（纯代码轻量实现）：ZIP/JAR、TAR、TAR.GZ/TGZ、GZ。
 * 7Z、XZ、BZ2 等由 FFmpeg 版的 ArchiveExtra（Apache Commons Compress）支持；
 * RAR 两版均不解压，界面弹窗提示。全部解压均做路径穿越防护。
 */
final class ArchiveUtil {
    private ArchiveUtil() {}

    static final class Entry {
        final String name;
        final long size;
        final boolean dir;
        Entry(String name, long size, boolean dir) {
            this.name = name; this.size = size; this.dir = dir;
        }
    }

    static String kind(File f) {
        String n = f.getName().toLowerCase(Locale.US);
        if (n.endsWith(".tar.gz") || n.endsWith(".tgz")) return "tar.gz";
        if (n.endsWith(".tar.xz") || n.endsWith(".txz")) return "tar.xz";
        if (n.endsWith(".tar.bz2") || n.endsWith(".tbz2") || n.endsWith(".tbz")) return "tar.bz2";
        if (n.endsWith(".zip") || n.endsWith(".jar")) return "zip";
        if (n.endsWith(".tar")) return "tar";
        if (n.endsWith(".7z")) return "7z";
        if (n.endsWith(".rar")) return "rar";
        if (n.endsWith(".gz")) return "gz";
        if (n.endsWith(".xz")) return "xz";
        if (n.endsWith(".bz2")) return "bz2";
        return "";
    }

    static boolean isArchive(File f) { return !kind(f).isEmpty(); }
    static boolean isRar(File f) { return "rar".equals(kind(f)); }
    /** 普通版可直接解的格式。 */
    static boolean supportedNormal(File f) {
        String k = kind(f);
        return k.equals("zip") || k.equals("tar") || k.equals("tar.gz") || k.equals("gz");
    }

    static List<Entry> list(File f) throws Exception {
        String k = kind(f);
        List<Entry> out = new ArrayList<>();
        if (k.equals("zip")) {
            try (ZipFile zf = new ZipFile(f)) {
                Enumeration<? extends ZipEntry> en = zf.entries();
                while (en.hasMoreElements() && out.size() < 500) {
                    ZipEntry e = en.nextElement();
                    out.add(new Entry(e.getName(), Math.max(0, e.getSize()), e.isDirectory()));
                }
            }
            return out;
        }
        if (k.equals("gz")) {
            out.add(new Entry(stripExt(f.getName()), -1, false));
            return out;
        }
        if (k.equals("tar") || k.equals("tar.gz")) {
            readTar(openTar(f, k), (name, size, dir, in) -> {
                if (out.size() < 500) out.add(new Entry(name, size, dir));
                return true;
            });
            return out;
        }
        throw new UnsupportedOperationException(k);
    }

    static int extractAll(File f, File outDir) throws Exception {
        String k = kind(f);
        outDir.mkdirs();
        String canon = outDir.getCanonicalPath();
        int[] count = {0};
        if (k.equals("zip")) {
            try (ZipInputStream zis = new ZipInputStream(
                    new BufferedInputStream(new FileInputStream(f)))) {
                ZipEntry e;
                while ((e = zis.getNextEntry()) != null && count[0] <= 20000) {
                    File out = safeOut(outDir, canon, e.getName());
                    if (out == null) continue;
                    if (e.isDirectory()) { out.mkdirs(); continue; }
                    writeStream(zis, out);
                    count[0]++;
                }
            }
            return count[0];
        }
        if (k.equals("gz")) {
            File out = safeOut(outDir, canon, stripExt(f.getName()));
            try (InputStream in = new GZIPInputStream(
                    new BufferedInputStream(new FileInputStream(f)))) {
                writeStream(in, out);
            }
            return 1;
        }
        if (k.equals("tar") || k.equals("tar.gz")) {
            readTar(openTar(f, k), (name, size, dir, in) -> {
                File out = safeOut(outDir, canon, name);
                if (out == null) return true;
                if (dir) { out.mkdirs(); return true; }
                writeStream(in, out);
                count[0]++;
                return count[0] <= 20000;
            });
            return count[0];
        }
        throw new UnsupportedOperationException(k);
    }

    static File extractOne(File f, String entryName, File destDir) throws Exception {
        String k = kind(f);
        String base = new File(entryName).getName();
        File out = unique(new File(destDir, base));
        if (k.equals("zip")) {
            try (ZipFile zf = new ZipFile(f)) {
                ZipEntry e = zf.getEntry(entryName);
                if (e == null) throw new IOException("条目不存在");
                try (InputStream in = zf.getInputStream(e)) { writeStream(in, out); }
            }
            return out;
        }
        if (k.equals("gz")) {
            try (InputStream in = new GZIPInputStream(
                    new BufferedInputStream(new FileInputStream(f)))) {
                writeStream(in, out);
            }
            return out;
        }
        if (k.equals("tar") || k.equals("tar.gz")) {
            boolean[] done = {false};
            readTar(openTar(f, k), (name, size, dir, in) -> {
                if (!dir && name.equals(entryName)) {
                    writeStream(in, out);
                    done[0] = true;
                    return false;
                }
                return true;
            });
            if (!done[0]) throw new IOException("条目不存在");
            return out;
        }
        throw new UnsupportedOperationException(k);
    }

    // ---------- TAR 解析（ustar / pax path / GNU 长名） ----------
    private interface TarHandler {
        boolean onEntry(String name, long size, boolean dir, InputStream in) throws Exception;
    }

    private static InputStream openTar(File f, String k) throws IOException {
        InputStream in = new BufferedInputStream(new FileInputStream(f));
        return k.equals("tar.gz") ? new GZIPInputStream(in) : in;
    }

    private static void readTar(InputStream raw, TarHandler handler) throws Exception {
        try (InputStream in = raw) {
            byte[] header = new byte[512];
            String longName = null;
            while (true) {
                int read = readFully(in, header);
                if (read < 512 || isZeroBlock(header)) break;
                String name = tarString(header, 0, 100);
                long size = tarOctal(header, 124, 12);
                char type = (char) header[156];
                String prefix = tarString(header, 345, 155);
                if (!prefix.isEmpty()) name = prefix + "/" + name;
                if (longName != null) { name = longName; longName = null; }
                long padded = ((size + 511) / 512) * 512;
                if (type == 'L') { // GNU 长文件名
                    byte[] data = new byte[(int) Math.min(size, 65536)];
                    readFully(in, data);
                    skipFully(in, padded - data.length);
                    longName = new String(data, Charset.forName("UTF-8")).replace("\0", "");
                    continue;
                }
                if (type == 'x' || type == 'g') { // pax 扩展头，取 path=
                    byte[] data = new byte[(int) Math.min(size, 65536)];
                    readFully(in, data);
                    skipFully(in, padded - data.length);
                    String pax = new String(data, Charset.forName("UTF-8"));
                    int i = pax.indexOf(" path=");
                    if (i >= 0) {
                        int end = pax.indexOf('\n', i);
                        longName = pax.substring(i + 6, end < 0 ? pax.length() : end);
                    }
                    continue;
                }
                boolean dir = type == '5' || name.endsWith("/");
                BoundedInputStream entryIn = new BoundedInputStream(in, size);
                boolean keepGoing = handler.onEntry(name, size, dir, entryIn);
                skipFully(in, padded - entryIn.consumed());
                if (!keepGoing) break;
            }
        }
    }

    private static final class BoundedInputStream extends InputStream {
        private final InputStream in;
        private long remaining;
        private long consumed = 0;
        BoundedInputStream(InputStream in, long size) { this.in = in; this.remaining = size; }
        long consumed() { return consumed; }
        @Override public int read() throws IOException {
            if (remaining <= 0) return -1;
            int b = in.read();
            if (b >= 0) { remaining--; consumed++; }
            return b;
        }
        @Override public int read(byte[] buf, int off, int len) throws IOException {
            if (remaining <= 0) return -1;
            int n = in.read(buf, off, (int) Math.min(len, remaining));
            if (n > 0) { remaining -= n; consumed += n; }
            return n;
        }
    }

    private static int readFully(InputStream in, byte[] buf) throws IOException {
        int off = 0;
        while (off < buf.length) {
            int n = in.read(buf, off, buf.length - off);
            if (n < 0) break;
            off += n;
        }
        return off;
    }

    private static void skipFully(InputStream in, long n) throws IOException {
        byte[] buf = new byte[8192];
        while (n > 0) {
            int r = in.read(buf, 0, (int) Math.min(buf.length, n));
            if (r < 0) break;
            n -= r;
        }
    }

    private static boolean isZeroBlock(byte[] b) {
        for (byte x : b) if (x != 0) return false;
        return true;
    }

    private static String tarString(byte[] b, int off, int len) {
        int end = off;
        while (end < off + len && b[end] != 0) end++;
        return new String(b, off, end - off, Charset.forName("UTF-8")).trim();
    }

    private static long tarOctal(byte[] b, int off, int len) {
        // GNU base-256 大文件编码
        if ((b[off] & 0x80) != 0) {
            long v = b[off] & 0x7F;
            for (int i = 1; i < len; i++) v = (v << 8) | (b[off + i] & 0xFF);
            return v;
        }
        String s = tarString(b, off, len);
        if (s.isEmpty()) return 0;
        try { return Long.parseLong(s, 8); } catch (NumberFormatException e) { return 0; }
    }

    // ---------- 通用 ----------
    static File safeOut(File outDir, String canon, String entryName) throws IOException {
        File out = new File(outDir, entryName);
        String path = out.getCanonicalPath();
        if (!path.equals(canon) && !path.startsWith(canon + File.separator)) return null;
        return out;
    }

    static void writeStream(InputStream in, File out) throws IOException {
        File parent = out.getParentFile();
        if (parent != null) parent.mkdirs();
        try (OutputStream os = new FileOutputStream(out)) {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
        }
    }

    static String stripExt(String name) {
        int i = name.lastIndexOf('.');
        return i > 0 ? name.substring(0, i) : name;
    }

    static File unique(File f) {
        if (!f.exists()) return f;
        String name = f.getName();
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name;
        String ext = dot > 0 ? name.substring(dot) : "";
        for (int i = 1; i < 10000; i++) {
            File c = new File(f.getParentFile(), base + " (" + i + ")" + ext);
            if (!c.exists()) return c;
        }
        return f;
    }
}
