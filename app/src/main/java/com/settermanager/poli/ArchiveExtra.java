package com.settermanager.poli;

import com.github.junrar.Archive;
import com.github.junrar.rarfile.FileHeader;
import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry;
import org.apache.commons.compress.archivers.sevenz.SevenZFile;
import org.apache.commons.compress.archivers.sevenz.SevenZOutputFile;
import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream;
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipFile;
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorOutputStream;
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.GZIPInputStream;

/**
 * FFmpeg 版专属全格式压缩支持（Apache Commons Compress + XZ for Java，
 * 均为 Apache-2.0 许可证）：7Z、TAR.XZ、TAR.BZ2、XZ、BZ2 及密码包。
 * 普通版不打包本类与相关 jar，经反射调用，避免普通版体积膨胀。
 * RAR 由 Junrar（UnRar 许可证，仅解压）支持 RAR4 及密码包；RAR5 解不了时界面弹窗提示。
 */
final class ArchiveExtra {
    private ArchiveExtra() {}

    public static List<ArchiveUtil.Entry> list(File f, String password) throws Exception {
        String k = ArchiveUtil.kind(f);
        List<ArchiveUtil.Entry> out = new ArrayList<>();
        if (k.equals("rar")) {
            try (Archive a = openRar(f, password)) {
                for (FileHeader h : a.getFileHeaders()) {
                    if (out.size() >= 500) break;
                    out.add(new ArchiveUtil.Entry(h.getFileName(), h.getUnpSize(), h.isDirectory()));
                }
            }
            return out;
        }
        if (k.equals("7z")) {
            try (SevenZFile z = open7z(f, password)) {
                SevenZArchiveEntry e;
                while ((e = z.getNextEntry()) != null && out.size() < 500)
                    out.add(new ArchiveUtil.Entry(e.getName(), e.getSize(), e.isDirectory()));
            }
            return out;
        }
        if (k.equals("zip")) {
            try (ZipFile z = openZip(f, password)) {
                Enumeration<ZipArchiveEntry> en = z.getEntries();
                while (en.hasMoreElements() && out.size() < 500) {
                    ZipArchiveEntry e = en.nextElement();
                    out.add(new ArchiveUtil.Entry(e.getName(), Math.max(0, e.getSize()), e.isDirectory()));
                }
            }
            return out;
        }
        if (k.equals("xz") || k.equals("bz2") || k.equals("gz")) {
            out.add(new ArchiveUtil.Entry(ArchiveUtil.stripExt(f.getName()), -1, false));
            return out;
        }
        if (k.startsWith("tar")) {
            try (TarArchiveInputStream in = openTar(f, k)) {
                TarArchiveEntry e;
                while ((e = in.getNextEntry()) != null && out.size() < 500)
                    out.add(new ArchiveUtil.Entry(e.getName(), e.getSize(), e.isDirectory()));
            }
            return out;
        }
        throw new UnsupportedOperationException(k);
    }

    public static int extractAll(File f, File outDir, String password) throws Exception {
        String k = ArchiveUtil.kind(f);
        outDir.mkdirs();
        String canon = outDir.getCanonicalPath();
        int count = 0;
        if (k.equals("rar")) {
            try (Archive a = openRar(f, password)) {
                for (FileHeader h : a.getFileHeaders()) {
                    if (count > 20000) break;
                    File out = ArchiveUtil.safeOut(outDir, canon, h.getFileName());
                    if (out == null) continue;
                    if (h.isDirectory()) { out.mkdirs(); continue; }
                    File parent = out.getParentFile();
                    if (parent != null) parent.mkdirs();
                    try (OutputStream os = new FileOutputStream(out)) {
                        a.extractFile(h, os);
                    }
                    count++;
                }
            }
            return count;
        }
        if (k.equals("7z")) {
            try (SevenZFile z = open7z(f, password)) {
                SevenZArchiveEntry e;
                byte[] buf = new byte[65536];
                while ((e = z.getNextEntry()) != null && count <= 20000) {
                    File out = ArchiveUtil.safeOut(outDir, canon, e.getName());
                    if (out == null) continue;
                    if (e.isDirectory()) { out.mkdirs(); continue; }
                    File parent = out.getParentFile();
                    if (parent != null) parent.mkdirs();
                    try (OutputStream os = new FileOutputStream(out)) {
                        int n;
                        while ((n = z.read(buf)) > 0) os.write(buf, 0, n);
                    }
                    count++;
                }
            }
            return count;
        }
        if (k.equals("zip")) {
            try (ZipFile z = openZip(f, password)) {
                Enumeration<ZipArchiveEntry> en = z.getEntries();
                while (en.hasMoreElements() && count <= 20000) {
                    ZipArchiveEntry e = en.nextElement();
                    File out = ArchiveUtil.safeOut(outDir, canon, e.getName());
                    if (out == null) continue;
                    if (e.isDirectory()) { out.mkdirs(); continue; }
                    try (InputStream in = z.getInputStream(e)) {
                        ArchiveUtil.writeStream(in, out);
                    }
                    count++;
                }
            }
            return count;
        }
        if (k.equals("xz") || k.equals("bz2") || k.equals("gz")) {
            File out = ArchiveUtil.safeOut(outDir, canon, ArchiveUtil.stripExt(f.getName()));
            try (InputStream in = openSingle(f, k)) {
                ArchiveUtil.writeStream(in, out);
            }
            return 1;
        }
        if (k.startsWith("tar")) {
            try (TarArchiveInputStream in = openTar(f, k)) {
                TarArchiveEntry e;
                while ((e = in.getNextEntry()) != null && count <= 20000) {
                    File out = ArchiveUtil.safeOut(outDir, canon, e.getName());
                    if (out == null) continue;
                    if (e.isDirectory()) { out.mkdirs(); continue; }
                    ArchiveUtil.writeStream(in, out);
                    count++;
                }
            }
            return count;
        }
        throw new UnsupportedOperationException(k);
    }

    public static File extractOne(File f, String entryName, File destDir, String password)
            throws Exception {
        String k = ArchiveUtil.kind(f);
        File out = ArchiveUtil.unique(new File(destDir, new File(entryName).getName()));
        if (k.equals("rar")) {
            try (Archive a = openRar(f, password)) {
                for (FileHeader h : a.getFileHeaders()) {
                    if (!h.isDirectory() && h.getFileName().equals(entryName)) {
                        try (OutputStream os = new FileOutputStream(out)) {
                            a.extractFile(h, os);
                        }
                        return out;
                    }
                }
            }
            throw new IOException("条目不存在");
        }
        if (k.equals("7z")) {
            try (SevenZFile z = open7z(f, password)) {
                SevenZArchiveEntry e;
                byte[] buf = new byte[65536];
                while ((e = z.getNextEntry()) != null) {
                    if (!e.isDirectory() && e.getName().equals(entryName)) {
                        try (OutputStream os = new FileOutputStream(out)) {
                            int n;
                            while ((n = z.read(buf)) > 0) os.write(buf, 0, n);
                        }
                        return out;
                    }
                }
            }
            throw new IOException("条目不存在");
        }
        if (k.equals("zip")) {
            try (ZipFile z = openZip(f, password)) {
                ZipArchiveEntry e = z.getEntry(entryName);
                if (e == null) throw new IOException("条目不存在");
                try (InputStream in = z.getInputStream(e)) {
                    ArchiveUtil.writeStream(in, out);
                }
            }
            return out;
        }
        if (k.equals("xz") || k.equals("bz2") || k.equals("gz")) {
            try (InputStream in = openSingle(f, k)) {
                ArchiveUtil.writeStream(in, out);
            }
            return out;
        }
        if (k.startsWith("tar")) {
            try (TarArchiveInputStream in = openTar(f, k)) {
                TarArchiveEntry e;
                while ((e = in.getNextEntry()) != null) {
                    if (!e.isDirectory() && e.getName().equals(entryName)) {
                        ArchiveUtil.writeStream(in, out);
                        return out;
                    }
                }
            }
            throw new IOException("条目不存在");
        }
        throw new UnsupportedOperationException(k);
    }

    /** 压缩为 7Z 或 TAR.GZ（FFmpeg 版）。 */
    public static void compress(List<File> files, File out, String format) throws Exception {
        if (format.equals("7z")) {
            try (SevenZOutputFile z = new SevenZOutputFile(out)) {
                for (File f : files) add7z(z, f, f.getName());
            }
            return;
        }
        try (OutputStream fos = new BufferedOutputStream(new FileOutputStream(out));
             OutputStream gz = new GzipCompressorOutputStream(fos);
             TarArchiveOutputStream tar = new TarArchiveOutputStream(gz)) {
            tar.setLongFileMode(TarArchiveOutputStream.LONGFILE_POSIX);
            for (File f : files) addTar(tar, f, f.getName());
        }
    }

    private static void add7z(SevenZOutputFile z, File f, String entry) throws IOException {
        SevenZArchiveEntry e = z.createArchiveEntry(f, entry);
        z.putArchiveEntry(e);
        if (f.isFile()) {
            try (InputStream in = new FileInputStream(f)) {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) z.write(buf, 0, n);
            }
        }
        z.closeArchiveEntry();
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File kid : kids) add7z(z, kid, entry + "/" + kid.getName());
        }
    }

    private static void addTar(TarArchiveOutputStream tar, File f, String entry) throws IOException {
        TarArchiveEntry e = new TarArchiveEntry(f, entry);
        tar.putArchiveEntry(e);
        if (f.isFile()) {
            try (InputStream in = new FileInputStream(f)) {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) tar.write(buf, 0, n);
            }
        }
        tar.closeArchiveEntry();
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File kid : kids) addTar(tar, kid, entry + "/" + kid.getName());
        }
    }

    private static Archive openRar(File f, String password) throws Exception {
        return password == null || password.isEmpty()
            ? new Archive(f) : new Archive(f, password);
    }

    private static SevenZFile open7z(File f, String password) throws IOException {
        return password == null || password.isEmpty()
            ? new SevenZFile(f)
            : new SevenZFile(f, password.toCharArray());
    }

    @SuppressWarnings("deprecation")
    private static ZipFile openZip(File f, String password) throws IOException {
        // Commons Compress 不支持加密 ZIP 解密，加密包会在读取时报错并提示
        return new ZipFile(f);
    }

    private static InputStream openSingle(File f, String k) throws IOException {
        InputStream in = new BufferedInputStream(new FileInputStream(f));
        if (k.equals("xz")) return new XZCompressorInputStream(in);
        if (k.equals("bz2")) return new BZip2CompressorInputStream(in);
        return new GZIPInputStream(in);
    }

    private static TarArchiveInputStream openTar(File f, String k) throws IOException {
        InputStream in = new BufferedInputStream(new FileInputStream(f));
        if (k.equals("tar.xz")) in = new XZCompressorInputStream(in);
        else if (k.equals("tar.bz2")) in = new BZip2CompressorInputStream(in);
        else if (k.equals("tar.gz")) in = new GZIPInputStream(in);
        return new TarArchiveInputStream(in);
    }
}
