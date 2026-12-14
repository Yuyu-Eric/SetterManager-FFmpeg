#!/bin/bash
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
rm -rf build
mkdir -p build/res build/gen build/classes build/dex
"$BT/aapt2" compile --dir app/src/main/res -o build/res.zip
"$BT/aapt2" link -o build/unsigned.apk -I "$ANDROID_JAR" \
  --manifest app/src/main/AndroidManifest.xml \
  --java build/gen --min-sdk-version 24 --target-sdk-version 34 \
  build/res.zip
find app/src/main/java build/gen -name "*.java" ! -name "ArchiveExtra.java" > build/sources.txt
javac -g:none -encoding UTF-8 -source 8 -target 8 -classpath "$ANDROID_JAR" \
  -d build/classes @build/sources.txt
# javac exit check: class must exist
test -f build/classes/com/settermanager/poli/MainActivity.class
"$BT/d8" --release --lib "$ANDROID_JAR" --min-api 24 --output build/dex \
  $(find build/classes -name "*.class")
cd build/dex && zip -q -9 ../unsigned.apk classes.dex && cd ../..
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk
# 签名口令通过环境变量传入，切勿写入口令到脚本或仓库
: "${SETTER_KEYSTORE_PASS:?请先设置环境变量 SETTER_KEYSTORE_PASS}"
if [ ! -f glassfm.keystore ]; then
  keytool -genkeypair -keystore glassfm.keystore -alias glassfm \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass "$SETTER_KEYSTORE_PASS" -keypass "$SETTER_KEYSTORE_PASS" \
    -dname "CN=Setter Manager, OU=Development, O=Setter Manager, C=CN"
fi
mkdir -p "$HOME/workspace/your_files"
# 仅 v2 签名（minSdk 24 支持），省去 v1/v3 签名块体积，普通版保持 200KB 内
  "$BT/apksigner" sign --v1-signing-enabled false --v2-signing-enabled true \
    --v3-signing-enabled false --v4-signing-enabled false --ks glassfm.keystore --ks-pass "pass:$SETTER_KEYSTORE_PASS" \
  --key-pass "pass:$SETTER_KEYSTORE_PASS" --ks-key-alias glassfm \
  --out "$HOME/workspace/your_files/setter-manager.apk" build/aligned.apk
cp "$HOME/workspace/your_files/setter-manager.apk" "$HOME/workspace/your_files/Setter管理器.apk"
cp "$HOME/workspace/your_files/setter-manager.apk" "$HOME/workspace/your_files/setter-manager-v1.4.12.apk"
echo "BUILD OK"
ls -lh "$HOME/workspace/your_files/Setter管理器.apk" "$HOME/workspace/your_files/setter-manager.apk"
