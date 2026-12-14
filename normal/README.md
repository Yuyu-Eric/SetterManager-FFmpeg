# Setter管理器 普通版

- 包名：`com.settermanager.poli`
- 应用名：Setter管理器
- 版本：1.4.12（versionCode 22）
- 体积：200 KB 以内，纯 Java 程序化 UI，无第三方库，不含 FFmpeg
- 适用：日常双栏文件管理，安装包小
- 本版仓库：https://github.com/Yuyu-Eric/SetterManager
- FFmpeg版仓库：https://github.com/Yuyu-Eric/SetterManager-FFmpeg（内置 FFmpeg 音视频转换与全格式压缩包）

普通版与 FFmpeg 版是两个独立仓库，共用同一套源码（`app/`），区别只在包名、应用名与是否打包 FFmpeg 二进制。构建：

```bash
export SETTER_KEYSTORE_PASS="你的签名口令"
./build.sh            # 只构建普通版
./build-variants.sh   # 同时构建普通版与 FFmpeg 版
```

产物：`Setter管理器.apk` / `setter-manager.apk` / `setter-manager-v1.4.12.apk`。
可与 FFmpeg 版（`com.settermanager.poli_ffmpeg`）同时安装，互不影响。
