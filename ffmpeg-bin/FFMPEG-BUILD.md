# FFmpeg arm64 构建说明（Setter管理器 FFmpeg版）

构建日期：2026-12-14
产物：`ffmpeg-bin/arm64-v8a/libffmpeg.so`（即 FFmpeg CLI 可执行文件改名，
打包进 APK 的 `lib/arm64-v8a/`，安装后从 `nativeLibraryDir` 直接 exec，
符合 Android 10+ W^X 限制）

| 项目 | 值 |
|---|---|
| FFmpeg 版本 | 7.1.5（7.1 分支最新稳定版，2026-06-20 发布） |
| 目标 | Android arm64-v8a（aarch64），minSdk / API 24，armv8-a + NEON |
| 产物大小 | 8,992,944 字节（8.58 MiB，strip 后；strip 前 10,157,280 字节） |
| 产物 SHA-256 | `c079fe11a2d4cba8717f2f5ec343c01c462a07a3eb1a60400d851c937dc51923` |
| 许可证（configure 判定） | LGPL version 2.1 or later（无 GPL / nonfree 组件） |

> 说明：应用代码里 OGG 转换写的是 `-c:a libvorbis`，这是外部库 libvorbis 的
> 编码器名（FFmpeg 原生 vorbis 编码器叫 `vorbis`，且为实验性质）。为保证
> OGG 按钮可用，本构建除任务要求的 LAME 外，额外从 Xiph 官方源码静态编译了
> libogg + libvorbis 并 `--enable-libvorbis`。两者均为 BSD-3-Clause，
> 与 LGPL 兼容，不改变整体许可证。

## 1. 源码来源与校验

全部从官方来源下载，并核对了校验和 / 签名：

| 组件 | 版本 | 官方来源 URL | 大小（字节） | 校验 |
|---|---|---|---|---|
| Android NDK | r27c（27.2.12479018） | https://dl.google.com/android/repository/android-ndk-r27c-linux.zip | 663,987,688 | SHA-1 `090e8083a715fdb1a3e402d0763c388abb03fb4e`，与 android/ndk 官方 release 页公布值一致；SHA-256 `59c2f6dc96743b5daf5d1626684640b20a6bd2b1d85b13156b90333741bad5cc` |
| FFmpeg | 7.1.5 | https://ffmpeg.org/releases/ffmpeg-7.1.5.tar.xz | 11,050,340 | 官方 PGP 签名 `ffmpeg-7.1.5.tar.xz.asc` 验证通过（Good signature，密钥指纹 `FCF9 86EA 15E6 E293 A564 4F10 B432 2F04 D676 58D8`，ffmpeg-devel@ffmpeg.org，公钥取自 https://ffmpeg.org/ffmpeg-devel.asc）；SHA-256 `de668509caf9e35e3cd162473441fdb29538c6d96ed080292b3cf9e6fc5d558f` |
| LAME | 3.100 | https://downloads.sourceforge.net/project/lame/lame/3.100/lame-3.100.tar.gz （官网 https://lame.sourceforge.io/ ） | 1,524,133 | SHA-256 `ddfe36cab873794038ae2c1210557ad34857a4b6bdc515785d1da9e175b1da1e`、MD5 `83e260acbe4389b54fe08e0bdbf7cddb`，与 Homebrew / conda / Blender 等发行方记录的该官方包校验和一致（LAME 官网未单独公布校验文件） |
| libogg | 1.3.6 | https://downloads.xiph.org/releases/ogg/libogg-1.3.6.tar.xz | 439,952 | SHA-256 `5c8253428e181840cd20d41f3ca16557a9cc04bad4a3d04cce84808677fa1061`，与 Xiph 官网 downloads 页公布值一致 |
| libvorbis | 1.3.7 | https://downloads.xiph.org/releases/vorbis/libvorbis-1.3.7.tar.xz | 1,203,792 | SHA-256 `b33cc4934322bcbf6efcbacf49e3ca01aadbea4114ec9589d1b1e9d20f72954b`，与 Xiph 官方发布公告 / downloads 页公布值一致 |

工具链：NDK r27c 内置 clang 18.0.3，
`aarch64-linux-android24-clang`（Target: aarch64-unknown-linux-android24），
`llvm-ar` / `llvm-ranlib` / `llvm-strip`。

## 2. 构建步骤

静态库（LAME / libogg / libvorbis）与 FFmpeg 均以
`-Os -fPIC -ffunction-sections -fdata-sections` 编译，链接时
`-Wl,--gc-sections -Wl,-z,max-page-size=16384`（16 KB 页对齐，
兼容新设备），最后 `llvm-strip --strip-all`。

### 2.1 LAME 3.100（静态库）

```sh
export CC=aarch64-linux-android24-clang AR=llvm-ar RANLIB=llvm-ranlib
export CFLAGS="-Os -fPIC -ffunction-sections -fdata-sections"
./configure --prefix=<prefix> --host=aarch64-linux-android \
  --disable-shared --enable-static \
  --disable-frontend --disable-decoder --disable-gtktest --disable-analyzer-hooks
make -j$(nproc) && make install
```

（LAME 3.100 不安装 pkg-config 文件，构建时手工补了一个 `libmp3lame.pc`，
`Libs.private: -lm`。）

### 2.2 libogg 1.3.6 / libvorbis 1.3.7（静态库）

```sh
# libogg
./configure --prefix=<prefix> --host=aarch64-linux-android \
  --disable-shared --enable-static
make -j$(nproc) && make install

# libvorbis
OGG_CFLAGS="-I<prefix>/include" OGG_LIBS="-L<prefix>/lib -logg" \
./configure --prefix=<prefix> --host=aarch64-linux-android \
  --disable-shared --enable-static \
  --disable-oggtest --disable-examples --disable-docs \
  --with-ogg=<prefix>
make -j$(nproc) && make install
```

### 2.3 FFmpeg 7.1.5

在独立 build 目录中 out-of-tree 配置（`PKG_CONFIG_LIBDIR=<prefix>/lib/pkgconfig`）：

```sh
../ffmpeg-7.1.5/configure \
  --prefix=/usr/local \
  --target-os=android --arch=aarch64 --cpu=armv8-a --enable-cross-compile \
  --cc=aarch64-linux-android24-clang --cxx=aarch64-linux-android24-clang++ \
  --ar=llvm-ar --ranlib=llvm-ranlib --strip=llvm-strip --nm=llvm-nm \
  --ld=aarch64-linux-android24-clang \
  --host-cc=gcc --pkg-config=pkg-config --pkg-config-flags=--static \
  --enable-static --disable-shared --enable-pic \
  --disable-gpl --disable-nonfree --disable-version3 \
  --disable-autodetect \
  --enable-libmp3lame --enable-libvorbis --enable-zlib \
  --enable-ffmpeg --disable-ffplay --disable-ffprobe \
  --disable-avdevice --disable-postproc --disable-network --disable-devices \
  --disable-doc --disable-htmlpages --disable-manpages \
  --disable-podpages --disable-txtpages \
  --disable-debug --disable-stripping \
  --enable-neon \
  --extra-cflags='-Os -ffunction-sections -fdata-sections -ffile-prefix-map=../ffmpeg-7.1.5=ffmpeg-7.1.5 -I../prefix/include' \
  --extra-ldflags='-L../prefix/lib -Wl,--gc-sections -Wl,-z,max-page-size=16384' \
  --extra-libs=-lm \
  --disable-everything \
  --enable-decoder='aac,aac_latm,ac3,adpcm_ima_wav,adpcm_ms,alac,amrnb,amrwb,ass,bmp,dca,eac3,flac,gif,h263,h264,hevc,mjpeg,movtext,mp2,mp2float,mp3,mp3float,mpeg1video,mpeg2video,mpeg4,opus,pcm_alaw,pcm_bluray,pcm_dvd,pcm_f32le,pcm_f64le,pcm_mulaw,pcm_s16be,pcm_s16le,pcm_s24le,pcm_s32le,pcm_u8,png,ssa,subrip,theora,vorbis,vp8,vp9,webvtt,wmav1,wmav2,wmapro' \
  --enable-encoder='aac,ac3,alac,ass,bmp,flac,gif,libmp3lame,libvorbis,mjpeg,movtext,mp2,mpeg4,opus,pcm_alaw,pcm_f32le,pcm_mulaw,pcm_s16be,pcm_s16le,pcm_s24le,pcm_s32le,pcm_u8,png,ssa,subrip,webvtt' \
  --enable-demuxer='aac,aiff,amr,amrnb,amrwb,asf,ass,avi,concat,data,flac,flv,image2,image2pipe,matroska,mov,mp3,mpegps,mpegts,mpegvideo,ogg,srt,wav,webvtt' \
  --enable-muxer='adts,aiff,amr,asf,ass,avi,flac,flv,gif,image2,image2pipe,ipod,matroska,matroska_audio,mov,mp3,mp4,mpegts,ogg,opus,srt,wav,webm,webvtt' \
  --enable-parser='aac,aac_latm,ac3,amr,bmp,dca,flac,gif,h263,h264,hevc,mjpeg,mpeg4video,mpegaudio,mpegvideo,opus,png,vorbis,vp8,vp9' \
  --enable-bsf='aac_adtstoasc,chomp,dump_extradata,extract_extradata,filter_units,h264_mp4toannexb,hevc_mp4toannexb,mpeg4_unpack_bframes,null,remove_extradata,setts,vp9_superframe,vp9_superframe_split' \
  --enable-filter='aformat,amerge,amix,anull,aresample,atempo,atrim,channelsplit,crop,format,fps,hflip,null,pad,pan,scale,setdar,setsar,transpose,trim,vflip,volume' \
  --enable-protocol='fd,file,pipe'
make -j$(nproc)
llvm-strip --strip-all -o libffmpeg.so ffmpeg
```

configure 输出结尾：`License: LGPL version 2.1 or later`。

## 3. 实际启用的组件（configure 输出，含自动依赖）

- **解码器**：aac, aac_latm, ac3, adpcm_ima_wav, adpcm_ms, alac, amrnb,
  amrwb, ass, bmp, dca, eac3, flac, gif, h263, h264, hevc, mjpeg, movtext,
  mp2, mp2float, mp3, mp3float, mpeg1video, mpeg2video, mpeg4, opus,
  pcm_alaw, pcm_bluray, pcm_dvd, pcm_f32le, pcm_f64le, pcm_mulaw,
  pcm_s16be, pcm_s16le, pcm_s24le, pcm_s32le, pcm_u8, png, ssa, subrip,
  theora, vorbis, vp3, vp8, vp9, webvtt, wmapro, wmav1, wmav2
- **编码器**：aac, ac3, alac, ass, bmp, flac, gif, h263, libmp3lame,
  libvorbis, mjpeg, movtext, mp2, mpeg4, opus, pcm_alaw, pcm_f32le,
  pcm_mulaw, pcm_s16be, pcm_s16le, pcm_s24le, pcm_s32le, pcm_u8, png,
  ssa, subrip, webvtt
- **解封装（demuxer）**：aac, aiff, amr, amrnb, amrwb, asf, ass, avi,
  concat, data, flac, flv, image2, image2pipe, matroska（mkv/webm）,
  mov（mp4/m4a/mov/3gp/m4v）, mp3, mpegps, mpegts, mpegvideo, ogg, srt,
  wav, webvtt
- **封装（muxer）**：adts（.aac）, aiff, amr, asf, ass, avi, flac, flv,
  gif, image2, image2pipe, ipod（.m4a）, latm, matroska, matroska_audio,
  mov, mp3, mp4, mpegts, ogg, opus, srt, wav, webm, webvtt
- **协议**：fd, file, pipe（无网络协议）
- **过滤器**：aformat, amerge, amix, anull, aresample, atempo, atrim,
  channelsplit, crop, format, fps, hflip, null, pad, pan, rotate, scale,
  setdar, setsar, transpose, trim, vflip, volume
  （abuffer/buffersink 等 filtergraph 源/汇由 FFmpeg 无条件编入）
- **parser / bsf**：见上面的 configure 参数（bsf 另自动启用
  pgs_frame_merge, vvc_mp4toannexb）

与应用转换功能的对应关系：

| 应用功能 | 命令要点 | 本构建支持 |
|---|---|---|
| 转 MP3 / 提取音频 MP3 | `-vn -c:a libmp3lame -b:a …` | ✅ LAME 3.100 静态编入 |
| 转 AAC | `-vn -c:a aac` → `.aac` | ✅ aac 编码器 + adts muxer |
| 转 M4A / 提取音频 M4A | `-vn -c:a aac` → `.m4a` | ✅ aac 编码器 + ipod muxer |
| 转 WAV | `-vn -c:a pcm_s16le` | ✅ |
| 转 FLAC | `-vn -c:a flac` | ✅ |
| 转 OGG | `-vn -c:a libvorbis -b:a …` | ✅ libvorbis 1.3.7 静态编入 |
| 视频转 MP4 | `-c:v mpeg4 -q:v 3 -c:a aac` | ✅ mpeg4 + aac 编码器 + mp4 muxer |
| 输入音频 | mp3/wav/flac/ogg/m4a/aac/amr | ✅ 对应 demuxer + 解码器（含 opus/alac/amrnb/amrwb） |
| 输入视频 | mp4/mkv/avi/mov/webm/3gp/m4v | ✅ mov/matroska/avi demuxer；h264/hevc/mpeg4/vp9/vp8/h263 解码，音频 aac/mp3/ac3/eac3/dca/opus/vorbis 等 |

限制（有意取舍，为减小体积）：

- 无 ffprobe / ffplay（只有 ffmpeg CLI）；无 avdevice、无网络协议
  （http/rtmp 等不可用，只能处理本地文件与 pipe）。
- 无 AV1 / VVC 解码；无 H.264 / HEVC 编码（x264/x265 为 GPL，未启用；
  视频转 MP4 用原生 mpeg4 编码）。
- opus 编码器为 FFmpeg 原生实验编码器，需 `-strict experimental` 才能用；
  opus 解码无此限制。未编入 libopus。
- 原生 vorbis 编码器未启用，OGG 编码走 libvorbis（应用正是这样调用的）。

## 4. ELF 信息（验证结果）

```
$ file libffmpeg.so
libffmpeg.so: ELF 64-bit LSB pie executable, ARM aarch64, version 1 (SYSV),
dynamically linked, interpreter /system/bin/linker64, stripped

$ readelf -h libffmpeg.so   # 节选
  Class: ELF64
  Type:  DYN (Position-Independent Executable file)
  Machine: AArch64

$ readelf -d libffmpeg.so   # 节选
  (NEEDED) Shared library: [libm.so]
  (NEEDED) Shared library: [libz.so]
  (NEEDED) Shared library: [libc.so]
  (FLAGS)  BIND_NOW
  (FLAGS_1) Flags: NOW PIE
  # 无 TEXTREL

$ readelf -lW libffmpeg.so  # 节选
  INTERP ... 
  LOAD 0x000000 ... R   align 0x4000
  LOAD 0x210140 ... R E align 0x4000
  LOAD 0x8346b0 ... RW  align 0x4000
  LOAD 0x892338 ... RW  align 0x4000
  GNU_STACK ... RW

$ readelf -p .note.android.ident libffmpeg.so
  Android / r27c / 12479018
```

- 依赖的动态库只有系统库 `libc.so`、`libm.so`、`libz.so`
  （均为 Android 系统库，API 24 起可用；不需要 libdl/liblog）。
  FFmpeg / LAME / libogg / libvorbis 全部静态编入。
- PIE 可执行文件（ET_DYN），解释器 `/system/bin/linker64`，
  LOAD 段 16 KB 对齐（0x4000），无 TEXTREL，已 strip。

## 5. 验证情况

- ✅ 源码校验和 / PGP 签名核对通过（见第 1 节）。
- ✅ configure 判定许可证为 LGPL-2.1+，启用组件清单与预期一致。
- ✅ `file` / `readelf` 确认 ARM aarch64 PIE、仅依赖系统库（见第 4 节）。
- ✅ 二进制字符串中含 `version 7.1.5`、`libmp3lame`、`libvorbis`
  及完整 configure 参数（`ffmpeg -buildconf` 可查看）。
- ⚠️ **未真机验证**：构建环境无 qemu-aarch64，也未在 Zuoyebang P20
  上实际运行。装到设备后建议先手动验证：

```sh
# 在设备上（或 adb shell）找到 nativeLibraryDir 后：
./libffmpeg.so -version
./libffmpeg.so -hide_banner -encoders | grep -E 'libmp3lame|libvorbis|aac|flac|mpeg4'
./libffmpeg.so -y -i test.wav -vn -c:a libmp3lame -b:a 192k out.mp3
./libffmpeg.so -y -i test.wav -vn -c:a libvorbis -b:a 192k out.ogg
./libffmpeg.so -y -i test.mp4 -c:v mpeg4 -q:v 3 -c:a aac -b:a 192k out.mp4
```

## 6. 许可证与源码链接

- **FFmpeg 7.1.5**：LGPL-2.1-or-later（本构建未启用 GPL / nonfree 组件，
  configure 判定为 “LGPL version 2.1 or later”）。
  源码：https://ffmpeg.org/releases/ffmpeg-7.1.5.tar.xz
  （官网 https://ffmpeg.org/download.html ，许可证说明
  https://ffmpeg.org/legal.html ）
- **LAME 3.100**：LGPL（源码包内 `COPYING` 为 GNU Library GPL v2，
  `LICENSE` 说明按 LGPL 使用）。
  源码：https://downloads.sourceforge.net/project/lame/lame/3.100/lame-3.100.tar.gz
  （官网 https://lame.sourceforge.io/ ）
- **libogg 1.3.6 / libvorbis 1.3.7**：BSD-3-Clause（Xiph.org Foundation）。
  源码：https://downloads.xiph.org/releases/ogg/libogg-1.3.6.tar.xz 、
  https://downloads.xiph.org/releases/vorbis/libvorbis-1.3.7.tar.xz
  （官网 https://xiph.org/downloads/ ）
- **zlib**：动态链接 Android 系统 `libz.so`，未静态编入。

分发提示：FFmpeg 与 LAME 为 LGPL 且为静态链接，分发 APK 时应保留
许可证声明并提供对应源码的获取方式（应用“关于”里已注明 FFmpeg / LAME
及源码网址；建议同时把本文件与各组件许可证文本随仓库 / APK 一并提供）。
