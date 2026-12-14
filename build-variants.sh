#!/bin/bash
# 构建两个版本（同一源码）：
#   普通版  com.settermanager.poli         Setter管理器
#   FFmpeg版 com.settermanager.poli_ffmpeg Setter管理器 FFmpeg版（可与普通版双装）
# FFmpeg 版需要先准备 ffmpeg-bin/arm64-v8a/libffmpeg.so（见 ffmpeg/README.md）。
set -e
cd "$(dirname "$0")"
export JAVA_TOOL_OPTIONS="-Xmx512m -Dfile.encoding=UTF-8"
export LANG=C.UTF-8
export LC_ALL=C.UTF-8
SDK="$HOME/workspace/android-sdk"
# build-tools 35 的 d8 才能处理新版压缩库 jar（34 的 d8 会崩）
BT="$SDK/build-tools/35.0.0"
[ -d "$BT" ] || BT="$SDK/build-tools/34.0.0"
ANDROID_JAR="$SDK/platforms/android-34/android.jar"
: "${SETTER_KEYSTORE_PASS:?请先设置环境变量 SETTER_KEYSTORE_PASS}"
OUT="$HOME/workspace/your_files"
mkdir -p "$OUT"

build_one() {
  local variant="$1" manifest="$2" apk_name="$3" extra_lib="$4"
  local work="build-$variant"
  rm -rf "$work"
  mkdir -p "$work/res" "$work/gen" "$work/classes" "$work/dex"
  "$BT/aapt2" compile --dir app/src/main/res -o "$work/res.zip"
  "$BT/aapt2" link -o "$work/unsigned.apk" -I "$ANDROID_JAR" \
    --manifest "$manifest" \
    --java "$work/gen" --custom-package com.settermanager.poli --min-sdk-version 24 --target-sdk-version 34 \
    "$work/res.zip"
  if [ "$variant" = "ffmpeg" ]; then
    find app/src/main/java "$work/gen" -name "*.java" > "$work/sources.txt"
  else
    # 普通版不打包 FFmpeg 版专属的 ArchiveExtra（全格式压缩库），控制体积
    find app/src/main/java "$work/gen" -name "*.java" ! -name "ArchiveExtra.java" > "$work/sources.txt"
  fi
  CP="$ANDROID_JAR"
  if [ "$variant" = "ffmpeg" ]; then
    CP="$ANDROID_JAR:$(ls ffmpeg-libs/*.jar | tr '\n' ':')"
  fi
  javac -g:none -encoding UTF-8 -source 8 -target 8 -classpath "$CP" \
    -d "$work/classes" @"$work/sources.txt"
  test -f "$work/classes/com/settermanager/poli/MainActivity.class"
  if [ "$variant" = "ffmpeg" ]; then
    "$BT/d8" --release --lib "$ANDROID_JAR" --min-api 24 --output "$work/dex" \
      $(find "$work/classes" -name "*.class") ffmpeg-libs/*.jar
  else
    "$BT/d8" --release --lib "$ANDROID_JAR" --min-api 24 --output "$work/dex" \
      $(find "$work/classes" -name "*.class")
  fi
  (cd "$work/dex" && zip -q -9 ../unsigned.apk classes*.dex)
  if [ -n "$extra_lib" ]; then
    test -f "$extra_lib"
    mkdir -p "$work/lib/arm64-v8a"
    cp "$extra_lib" "$work/lib/arm64-v8a/libffmpeg.so"
    # 原生库不压缩存储，安装时解压到 nativeLibraryDir 供 exec
    (cd "$work" && zip -q -0 unsigned.apk lib/arm64-v8a/libffmpeg.so)
  fi
  "$BT/zipalign" -f -p 4 "$work/unsigned.apk" "$work/aligned.apk"
  # 仅 v2 签名（minSdk 24 支持），省去 v1/v3 签名块体积，普通版保持 200KB 内
  "$BT/apksigner" sign --v1-signing-enabled false --v2-signing-enabled true \
    --v3-signing-enabled false --v4-signing-enabled false --ks glassfm.keystore --ks-pass "pass:$SETTER_KEYSTORE_PASS" \
    --key-pass "pass:$SETTER_KEYSTORE_PASS" --ks-key-alias glassfm \
    --out "$OUT/$apk_name" "$work/aligned.apk"
  echo "BUILD OK $variant -> $OUT/$apk_name"
  ls -lh "$OUT/$apk_name"
}

# 普通版
build_one normal app/src/main/AndroidManifest.xml "setter-manager.apk" ""
cp "$OUT/setter-manager.apk" "$OUT/Setter管理器.apk"
cp "$OUT/setter-manager.apk" "$OUT/setter-manager-v1.4.13.apk"

# FFmpeg 版：包名加 _ffmpeg、应用名标注、Provider authority 跟随包名
mkdir -p build-ffmpeg-manifest
sed -e 's/package="com.settermanager.poli"/package="com.settermanager.poli_ffmpeg"/' \
    -e 's/android:label="Setter管理器"/android:label="Setter管理器 FFmpeg版" android:extractNativeLibs="true"/' \
    -e 's/com.settermanager.poli.share/com.settermanager.poli_ffmpeg.share/' \
    app/src/main/AndroidManifest.xml > build-ffmpeg-manifest/AndroidManifest.xml
build_one ffmpeg build-ffmpeg-manifest/AndroidManifest.xml "setter-manager-ffmpeg.apk" \
  "ffmpeg-bin/arm64-v8a/libffmpeg.so"
cp "$OUT/setter-manager-ffmpeg.apk" "$OUT/Setter管理器-FFmpeg版.apk"
cp "$OUT/setter-manager-ffmpeg.apk" "$OUT/setter-manager-ffmpeg-v1.4.13.apk"
echo "ALL BUILD OK"
