package com.settermanager.poli;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 文本解码、XML/JSON 格式化与 Android 二进制 XML（AXML）轻量解析。
 * 纯 Java 实现、无 Android 依赖，便于在桌面 JVM 上用样例文件验证。
 */
final class XmlText {
    private XmlText() {}

    static final class Decoded {
        String text = "";
        String charset = "UTF-8";
        boolean binaryXml = false;
        boolean binaryFallback = false;
    }

    // ---------- 二进制 XML 检测 ----------
    static boolean isBinaryXml(byte[] d) {
        // ResChunk_header: type=0x0003 (RES_XML_TYPE), headerSize=8, size=文件长
        return d != null && d.length >= 8
            && u16(d, 0) == 0x0003 && u16(d, 2) == 8
            && u32(d, 4) >= 8 && u32(d, 4) <= d.length + 4096;
    }

    // ---------- 文本解码：BOM / UTF-8 严格 / GB18030 / UTF-16 启发式 ----------
    static Decoded decode(byte[] data) {
        Decoded r = new Decoded();
        if (data == null || data.length == 0) return r;
        if (isBinaryXml(data)) {
            r.binaryXml = true;
            r.charset = "AXML";
            try {
                r.text = parseBinaryXml(data);
            } catch (Exception e) {
                r.binaryFallback = true;
                r.text = "（二进制 XML 解析失败：" + e.getMessage()
                    + "，以下为十六进制预览）\n\n" + hexDump(data, 4096);
            }
            return r;
        }
        // BOM
        if (data.length >= 3 && (data[0] & 0xFF) == 0xEF && (data[1] & 0xFF) == 0xBB && (data[2] & 0xFF) == 0xBF) {
            r.charset = "UTF-8";
            r.text = new String(data, 3, data.length - 3, Charset.forName("UTF-8"));
            return r;
        }
        if (data.length >= 2 && (data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xFE) {
            r.charset = "UTF-16LE";
            r.text = new String(data, 2, data.length - 2, Charset.forName("UTF-16LE"));
            return r;
        }
        if (data.length >= 2 && (data[0] & 0xFF) == 0xFE && (data[1] & 0xFF) == 0xFF) {
            r.charset = "UTF-16BE";
            r.text = new String(data, 2, data.length - 2, Charset.forName("UTF-16BE"));
            return r;
        }
        // 无 BOM 的 UTF-16：大量 0x00 出现在奇/偶位
        int pairs = Math.min(data.length / 2, 512);
        if (pairs >= 8) {
            int zeroOdd = 0, zeroEven = 0;
            for (int i = 0; i < pairs; i++) {
                if (data[i * 2] == 0) zeroEven++;
                if (data[i * 2 + 1] == 0) zeroOdd++;
            }
            if (zeroOdd > pairs * 0.6 && zeroEven < pairs * 0.1) {
                r.charset = "UTF-16LE";
                r.text = new String(data, Charset.forName("UTF-16LE"));
                return r;
            }
            if (zeroEven > pairs * 0.6 && zeroOdd < pairs * 0.1) {
                r.charset = "UTF-16BE";
                r.text = new String(data, Charset.forName("UTF-16BE"));
                return r;
            }
        }
        String utf8 = decodeStrict(data, "UTF-8");
        if (utf8 != null) { r.charset = "UTF-8"; r.text = utf8; return r; }
        // 中文 Windows 常见 GBK/GB18030 编码的 xml/txt
        String gb = decodeStrict(data, "GB18030");
        if (gb != null && countReplacement(gb) == 0) { r.charset = "GB18030"; r.text = gb; return r; }
        r.charset = "ISO-8859-1";
        r.text = new String(data, Charset.forName("ISO-8859-1"));
        return r;
    }

    private static String decodeStrict(byte[] data, String cs) {
        try {
            return Charset.forName(cs).newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(data)).toString();
        } catch (CharacterCodingException | RuntimeException e) {
            return null;
        }
    }

    private static int countReplacement(String s) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) if (s.charAt(i) == '\uFFFD') n++;
        return n;
    }

    /** 未知扩展名文件内容嗅探：像文本才进文本查看器。 */
    static boolean looksLikeText(byte[] d) {
        if (d == null || d.length == 0) return true;
        if (isBinaryXml(d)) return true;
        int n = Math.min(d.length, 8192);
        int ctrl = 0;
        for (int i = 0; i < n; i++) {
            int b = d[i] & 0xFF;
            if (b == 0) return false;
            if (b < 0x09 || (b > 0x0D && b < 0x20)) ctrl++;
        }
        return ctrl <= n / 50 + 2;
    }

    static String hexDump(byte[] d, int maxBytes) {
        StringBuilder sb = new StringBuilder();
        int n = Math.min(d.length, maxBytes);
        for (int off = 0; off < n; off += 16) {
            sb.append(String.format(Locale.US, "%08x  ", off));
            StringBuilder ascii = new StringBuilder();
            for (int i = 0; i < 16; i++) {
                if (off + i < n) {
                    int b = d[off + i] & 0xFF;
                    sb.append(String.format(Locale.US, "%02x ", b));
                    ascii.append(b >= 32 && b < 127 ? (char) b : '.');
                } else sb.append("   ");
            }
            sb.append(' ').append(ascii).append('\n');
        }
        if (d.length > n) sb.append("…（共 ").append(d.length).append(" 字节，仅预览前 ").append(n).append(" 字节）\n");
        return sb.toString();
    }

    // ---------- XML 格式化（缩进） ----------
    static String formatXml(String xml) {
        if (xml == null) return "";
        List<String> tokens = tokenizeXml(xml.trim());
        if (tokens.isEmpty()) return xml;
        StringBuilder out = new StringBuilder();
        int indent = 0;
        for (int i = 0; i < tokens.size(); i++) {
            String t = tokens.get(i);
            if (t.startsWith("</")) {
                indent = Math.max(0, indent - 1);
                appendLine(out, indent, t);
            } else if (t.startsWith("<")) {
                boolean selfClose = t.endsWith("/>") || t.startsWith("<?") || t.startsWith("<!")
                    || isVoidHtmlTag(t);
                // <tag>文本</tag> 一行显示
                if (!selfClose && i + 2 < tokens.size()
                        && !tokens.get(i + 1).startsWith("<")
                        && tokens.get(i + 2).startsWith("</")) {
                    appendLine(out, indent, t + tokens.get(i + 1).trim() + tokens.get(i + 2));
                    i += 2;
                } else {
                    appendLine(out, indent, t);
                    if (!selfClose) indent++;
                }
            } else {
                String text = t.trim();
                if (!text.isEmpty()) appendLine(out, indent, text);
            }
        }
        return out.toString().trim();
    }

    private static void appendLine(StringBuilder out, int indent, String line) {
        for (int i = 0; i < indent; i++) out.append("  ");
        out.append(line).append('\n');
    }

    private static boolean isVoidHtmlTag(String t) {
        String s = t.toLowerCase(Locale.US);
        return s.startsWith("<br") || s.startsWith("<hr") || s.startsWith("<img")
            || s.startsWith("<input") || s.startsWith("<meta") || s.startsWith("<link");
    }

    private static List<String> tokenizeXml(String s) {
        List<String> tokens = new ArrayList<>();
        int i = 0, n = s.length();
        while (i < n) {
            int lt = s.indexOf('<', i);
            if (lt < 0) { tokens.add(s.substring(i)); break; }
            if (lt > i) tokens.add(s.substring(i, lt));
            int end;
            if (s.startsWith("<!--", lt)) {
                int e = s.indexOf("-->", lt + 4);
                end = e < 0 ? n : e + 3;
            } else if (s.startsWith("<![CDATA[", lt)) {
                int e = s.indexOf("]]>", lt + 9);
                end = e < 0 ? n : e + 3;
            } else {
                // 标签内可能有引号包裹的 >，逐字扫描
                int j = lt + 1;
                char quote = 0;
                while (j < n) {
                    char c = s.charAt(j);
                    if (quote != 0) { if (c == quote) quote = 0; }
                    else if (c == '"' || c == '\'') quote = c;
                    else if (c == '>') { j++; break; }
                    j++;
                }
                end = Math.min(j, n);
            }
            tokens.add(s.substring(lt, end));
            i = end;
        }
        return tokens;
    }

    // ---------- JSON 格式化 ----------
    static String formatJson(String json) {
        if (json == null) return "";
        String s = json.trim();
        StringBuilder out = new StringBuilder();
        int indent = 0;
        boolean inStr = false, esc = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (inStr) {
                out.append(c);
                if (esc) esc = false;
                else if (c == '\\') esc = true;
                else if (c == '"') inStr = false;
                continue;
            }
            switch (c) {
                case '"': inStr = true; out.append(c); break;
                case '{': case '[': {
                    char close = c == '{' ? '}' : ']';
                    int j = i + 1;
                    while (j < s.length() && Character.isWhitespace(s.charAt(j))) j++;
                    if (j < s.length() && s.charAt(j) == close) {
                        out.append(c).append(close); i = j;
                    } else {
                        out.append(c).append('\n');
                        indent++;
                        for (int k = 0; k < indent; k++) out.append("  ");
                    }
                    break;
                }
                case '}': case ']':
                    indent = Math.max(0, indent - 1);
                    out.append('\n');
                    for (int k = 0; k < indent; k++) out.append("  ");
                    out.append(c);
                    break;
                case ',':
                    out.append(",\n");
                    for (int k = 0; k < indent; k++) out.append("  ");
                    break;
                case ':': out.append(": "); break;
                default:
                    if (!Character.isWhitespace(c)) out.append(c);
            }
        }
        return out.toString();
    }

    // ---------- Android 二进制 XML（AXML）解析 ----------
    private static int u16(byte[] d, int off) {
        return (d[off] & 0xFF) | ((d[off + 1] & 0xFF) << 8);
    }
    private static int u32(byte[] d, int off) {
        return (d[off] & 0xFF) | ((d[off + 1] & 0xFF) << 8)
            | ((d[off + 2] & 0xFF) << 16) | ((d[off + 3] & 0xFF) << 24);
    }

    static String parseBinaryXml(byte[] d) throws Exception {
        if (!isBinaryXml(d)) throw new Exception("不是二进制 XML");
        List<String> strings = new ArrayList<>();
        Map<String, String> uriToPrefix = new HashMap<>();
        List<String[]> pendingNs = new ArrayList<>(); // [prefix, uri] 待声明
        StringBuilder out = new StringBuilder();
        out.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n");
        int indent = 0;
        boolean lastWasStart = false;
        int off = u16(d, 2); // 跳过文件头
        int limit = Math.min(d.length, u32(d, 4));
        while (off + 8 <= limit) {
            int type = u16(d, off);
            int headerSize = u16(d, off + 2);
            int size = u32(d, off + 4);
            if (size < 8 || off + size > d.length + 8) break;
            switch (type) {
                case 0x0001: // RES_STRING_POOL_TYPE
                    strings = parseStringPool(d, off);
                    break;
                case 0x0100: { // START_NAMESPACE: line, comment, prefix, uri
                    String prefix = str(strings, u32(d, off + 16));
                    String uri = str(strings, u32(d, off + 20));
                    if (!prefix.isEmpty()) uriToPrefix.put(uri, prefix);
                    pendingNs.add(new String[]{prefix, uri});
                    break;
                }
                case 0x0101: // END_NAMESPACE
                    break;
                case 0x0102: { // START_ELEMENT
                    int ns = u32(d, off + 16);
                    String name = qualified(strings, uriToPrefix, ns, u32(d, off + 20));
                    int attrStart = u16(d, off + 24);
                    int attrSize = u16(d, off + 26);
                    int attrCount = u16(d, off + 28);
                    StringBuilder line = new StringBuilder();
                    for (int i = 0; i < indent; i++) line.append("  ");
                    line.append('<').append(name);
                    for (String[] p : pendingNs) {
                        if (!p[0].isEmpty())
                            line.append(" xmlns:").append(p[0]).append("=\"").append(escAttr(p[1])).append('"');
                    }
                    pendingNs.clear();
                    int attrOff = off + 16 + attrStart;
                    for (int a = 0; a < attrCount; a++) {
                        int ao = attrOff + a * Math.max(attrSize, 20);
                        if (ao + 20 > d.length) break;
                        String aName = qualified(strings, uriToPrefix, u32(d, ao), u32(d, ao + 4));
                        int raw = u32(d, ao + 8);
                        int dataType = d[ao + 15] & 0xFF;
                        int data = u32(d, ao + 16);
                        String value = raw != -1 ? str(strings, raw)
                            : typedValue(strings, dataType, data);
                        line.append(' ').append(aName).append("=\"").append(escAttr(value)).append('"');
                    }
                    line.append('>');
                    out.append(line).append('\n');
                    indent++;
                    lastWasStart = true;
                    break;
                }
                case 0x0103: { // END_ELEMENT
                    indent = Math.max(0, indent - 1);
                    String name = qualified(strings, uriToPrefix, u32(d, off + 16), u32(d, off + 20));
                    if (lastWasStart) {
                        // 空元素：把上一行 <tag> 改成 <tag/>
                        int nl = out.lastIndexOf("\n", out.length() - 2);
                        String prev = out.substring(nl + 1, out.length() - 1);
                        if (prev.trim().startsWith("<" + name) && prev.endsWith(">")) {
                            out.setLength(nl + 1);
                            out.append(prev, 0, prev.length() - 1).append("/>\n");
                            lastWasStart = false;
                            break;
                        }
                    }
                    for (int i = 0; i < indent; i++) out.append("  ");
                    out.append("</").append(name).append(">\n");
                    lastWasStart = false;
                    break;
                }
                case 0x0104: { // TEXT
                    String text = str(strings, u32(d, off + 20)).trim();
                    if (!text.isEmpty()) {
                        for (int i = 0; i < indent; i++) out.append("  ");
                        out.append(escText(text)).append('\n');
                    }
                    lastWasStart = false;
                    break;
                }
                default:
                    break; // 资源映射等 chunk 跳过
            }
            if (size <= 0) break;
            off += size;
        }
        if (strings.isEmpty()) throw new Exception("未找到字符串池");
        return out.toString().trim();
    }

    private static String qualified(List<String> strings, Map<String, String> uriToPrefix,
                                    int nsIdx, int nameIdx) {
        String name = str(strings, nameIdx);
        // 结构校验：标签/属性名不合法说明文件损坏，抛错走十六进制兜底
        if (!name.matches("[A-Za-z_][\\w:.-]*"))
            throw new IllegalArgumentException("非法名称: " + name);
        if (nsIdx == -1) return name;
        String uri = str(strings, nsIdx);
        String prefix = uriToPrefix.get(uri);
        return prefix == null || prefix.isEmpty() ? name : prefix + ":" + name;
    }

    private static String str(List<String> strings, int idx) {
        return idx >= 0 && idx < strings.size() && strings.get(idx) != null ? strings.get(idx) : "";
    }

    private static List<String> parseStringPool(byte[] d, int off) {
        List<String> result = new ArrayList<>();
        int headerSize = u16(d, off + 2);
        int count = u32(d, off + 8);
        int flags = u32(d, off + 16);
        int stringsStart = u32(d, off + 20);
        boolean utf8 = (flags & 0x100) != 0;
        for (int i = 0; i < count; i++) {
            int rel = u32(d, off + headerSize + i * 4);
            int pos = off + stringsStart + rel;
            try {
                result.add(utf8 ? readUtf8String(d, pos) : readUtf16String(d, pos));
            } catch (Exception e) {
                result.add("");
            }
        }
        return result;
    }

    private static String readUtf16String(byte[] d, int pos) {
        int len = u16(d, pos); pos += 2;
        if ((len & 0x8000) != 0) {
            len = ((len & 0x7FFF) << 16) | u16(d, pos);
            pos += 2;
        }
        return new String(d, pos, Math.min(len * 2, d.length - pos), Charset.forName("UTF-16LE"));
    }

    private static String readUtf8String(byte[] d, int pos) {
        // 先字符数长度，再字节数长度，各为 1-2 字节变长
        int[] p = {pos};
        readLen8(d, p);
        int byteLen = readLen8(d, p);
        return new String(d, p[0], Math.min(byteLen, d.length - p[0]), Charset.forName("UTF-8"));
    }

    private static int readLen8(byte[] d, int[] p) {
        int len = d[p[0]++] & 0xFF;
        if ((len & 0x80) != 0) len = ((len & 0x7F) << 8) | (d[p[0]++] & 0xFF);
        return len;
    }

    private static String typedValue(List<String> strings, int type, int data) {
        switch (type) {
            case 0x00: return "";
            case 0x01: return "@" + String.format(Locale.US, "%08x", data);
            case 0x02: return "?" + String.format(Locale.US, "%08x", data);
            case 0x03: return str(strings, data);
            case 0x04: return Float.toString(Float.intBitsToFloat(data));
            case 0x05: return dimension(data);
            case 0x06: return fraction(data);
            case 0x10: return Integer.toString(data);
            case 0x11: return "0x" + Integer.toHexString(data);
            case 0x12: return data != 0 ? "true" : "false";
            case 0x1c: case 0x1d: case 0x1e: case 0x1f:
                return "#" + String.format(Locale.US, "%08x", data);
            default: return Integer.toString(data);
        }
    }

    private static String dimension(int data) {
        String[] units = {"px", "dp", "sp", "pt", "in", "mm"};
        float value = complexToFloat(data);
        int unit = data & 0xF;
        return trimFloat(value) + (unit < units.length ? units[unit] : "");
    }

    private static String fraction(int data) {
        float value = complexToFloat(data) * 100f;
        return trimFloat(value) + ((data & 0xF) == 1 ? "%p" : "%");
    }

    private static float complexToFloat(int data) {
        float[] mults = {1f / (1 << 8), 1f / (1 << 15), 1f / (1 << 23), 1f / (1L << 31)};
        return (data & 0xFFFFFF00) * mults[(data >> 4) & 0x3];
    }

    private static String trimFloat(float v) {
        if (v == Math.floor(v)) return Integer.toString((int) v);
        return String.format(Locale.US, "%.2f", v).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    private static String escAttr(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace("\"", "&quot;");
    }
    private static String escText(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
