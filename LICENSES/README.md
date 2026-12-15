# 开源许可证

Setter管理器本体以 MIT 许可证发布，见仓库根目录 [`LICENSE`](../LICENSE)。
两版共用：液态玻璃边缘折射/色散画法参考了 AndroidLiquidGlass（Kyant0，Apache-2.0，
https://github.com/Kyant0/AndroidLiquidGlass）与 Liquid-Glass-Android（QWEA0，MIT，
https://github.com/QWEA0/Liquid-Glass-Android），按纯 Java Canvas 重新实现，许可证原文
见 `AndroidLiquidGlass-Apache-2.0.txt`、`Liquid-Glass-Android-MIT.txt`。
FFmpeg 版另包含以下第三方组件，许可证原文均在本文件夹：

| 组件 | 版本 | 许可证 | 原文 | 源码 |
| --- | --- | --- | --- | --- |
| FFmpeg | 7.1.5 | LGPL-2.1-or-later（构建未启用 GPL / nonfree 组件，如 x264） | `FFmpeg-COPYING.LGPLv2.1.txt`、`FFmpeg-LICENSE.md` | https://ffmpeg.org/download.html |
| LAME | 3.100 | LGPL-2.0 | `LAME-COPYING.txt` | https://lame.sourceforge.io |
| libogg | 1.3.6 | BSD-3-Clause | `libogg-COPYING.txt` | https://xiph.org/ogg/ |
| libvorbis | 1.3.7 | BSD-3-Clause | `libvorbis-COPYING.txt` | https://xiph.org/vorbis/ |
| Apache Commons Compress | 1.28.0 | Apache-2.0 | `Apache-2.0.txt`、`commons-compress-NOTICE.txt` | https://commons.apache.org/proper/commons-compress/ |
| Apache Commons IO | 2.20.0 | Apache-2.0 | `Apache-2.0.txt`、`commons-io-NOTICE.txt` | https://commons.apache.org/proper/commons-io/ |
| Apache Commons Lang | 3.18.0 | Apache-2.0 | `Apache-2.0.txt`、`commons-lang3-NOTICE.txt` | https://commons.apache.org/proper/commons-lang/ |
| XZ for Java | 1.13 | BSD Zero Clause (0BSD) | `xz-java-0BSD.txt` | https://tukaani.org/xz/java.html |
| Junrar | 8.1.2 | UnRar License（仅解压用途，不得用于开发 RAR 压缩） | `junrar-LICENSE.txt` | https://github.com/junrar/junrar |

FFmpeg 构建配置与校验和见 `../ffmpeg-bin/FFMPEG-BUILD.md`；若构建启用了 GPL 组件（如 x264），
FFmpeg 二进制整体按 GPL 发布，本表与应用关于页会同步如实标注。
