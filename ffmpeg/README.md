# Setter管理器 FFmpeg版

- 包名：`com.settermanager.poli_ffmpeg`（普通版包名加 `_ffmpeg`，可与普通版双装）
- 应用名：Setter管理器 FFmpeg版
- 版本：1.4.13（versionCode 23）
- 体积：含 FFmpeg arm64 二进制，明显大于普通版（见发布页实际大小）
- 适用：需要音频/视频格式转换的用户，仅 arm64 设备
- 本版仓库：https://github.com/Yuyu-Eric/SetterManager-FFmpeg
- 普通版仓库：https://github.com/Yuyu-Eric/SetterManager（200 KB 以内，无 FFmpeg）

## 功能（转换入口）

- 音频格式转换：MP3 / AAC / M4A / WAV / FLAC / OGG 互转，可选码率（128/192/256/320 kbps），带进度与取消
- 视频转换 / 提取音频：提取 MP3/M4A 音频，或视频转 MP4
- 输出目录：`Download/Setter转换`
- 压缩包全格式：7Z / XZ / BZ2 / TAR.XZ / TAR.BZ2 / RAR（RAR4 及密码包，Junrar 解压）查看与解压，压缩为 7Z / TAR.GZ；密码包弹窗输入密码；RAR5 等解不了时弹窗提示暂不支持。普通版仅 ZIP / TAR / TAR.GZ / GZ

点开音频文件，播放页点「转换格式」；点开视频文件点「转换 / 提取音频」；长按菜单与工具箱顶部也有转换入口。转换页依次选格式、选码率、点「开始转换」，完成弹窗可播放或打开所在文件夹。ncm 是网易云音乐加密格式，FFmpeg 不能直接解码，需先解密为 mp3/flac 才能转换，点开 ncm 会弹窗说明。

## FFmpeg 二进制与执行方式

FFmpeg 可执行文件以 `lib/arm64-v8a/libffmpeg.so` 形式打包进 APK，安装后由系统解压到应用的 `nativeLibraryDir`（可执行目录），应用直接 exec 该文件，符合 Android 10+ 的 W^X 限制（应用私有目录不可执行）。构建信息（版本、来源、configure 参数、校验和）见 `../ffmpeg-bin/FFMPEG-BUILD.md`。

## 许可证

- FFmpeg 7.1.5：LGPL-2.1-or-later（本构建未启用 GPL/nonfree 组件，如 x264），源码 https://ffmpeg.org/download.html，原文见 `../LICENSES/FFmpeg-COPYING.LGPLv2.1.txt`
- LAME（MP3 编码）：LGPL-2.0，源码 https://lame.sourceforge.io，原文见 `../LICENSES/LAME-COPYING.txt`
- libogg 1.3.6 / libvorbis 1.3.7（OGG 编码）：BSD-3-Clause，源码 https://xiph.org，原文见 `../LICENSES/libogg-COPYING.txt`、`../LICENSES/libvorbis-COPYING.txt`
- Apache Commons Compress / Commons IO / Commons Lang：Apache-2.0；XZ for Java：BSD Zero Clause (0BSD)，原文见 `../LICENSES/`
- Junrar：UnRar 许可证（仅允许解压用途，不得用于开发 RAR 压缩），https://github.com/junrar/junrar
- Setter管理器本体：MIT，见仓库根目录 `LICENSE`

## 构建

先按 `../ffmpeg-bin/FFMPEG-BUILD.md` 准备 `ffmpeg-bin/arm64-v8a/libffmpeg.so`，再：

```bash
export SETTER_KEYSTORE_PASS="你的签名口令"
./build-variants.sh
```

产物：`Setter管理器-FFmpeg版.apk` / `setter-manager-ffmpeg.apk` / `setter-manager-ffmpeg-v1.4.13.apk`。
