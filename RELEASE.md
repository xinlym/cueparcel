# CueParcel v1.0.0

[Windows x64](https://github.com/xinlym/cueparcel/releases/download/v1.0.0/CueParcel-windows-x64.zip) · [macOS Apple silicon](https://github.com/xinlym/cueparcel/releases/download/v1.0.0/CueParcel-macos-arm64.zip) · [macOS Intel](https://github.com/xinlym/cueparcel/releases/download/v1.0.0/CueParcel-macos-x64.zip) · [Android](https://github.com/xinlym/cueparcel/releases/download/v1.0.0/CueParcel-android.apk)

Choose local SRT files, shift **Earlier** or **Later**, then review the cue counts, first timestamps and skip reasons. **Later 1500** changes 00:00:02,000 to 00:00:03,500. Export valid copies to one new ZIP. Choose a new filename on desktop or a folder on Android. Processing stays offline and leaves the originals unchanged.

- Use numbered UTF-8 SRT with optional BOM. Up to 64 files, 2 MiB each and 8 MiB total. Enter 1–9 digits for a positive millisecond shift. Malformed files and times outside 00:00:00,000–99:59:59,999 are skipped.
- Automatic language selection with English fallback and saved overrides for English, Simplified Chinese, Traditional Chinese and Japanese.
- **Windows** is unsigned. Extract everything to a simple English path before opening CueParcel.exe. **macOS** is signed ad hoc and is not notarized. **Android** is a signed APK for API 26–36.
- Desktop runtime with legal notices included. [Eclipse Temurin 17.0.21.1+2 source](https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.21.1%2B2/OpenJDK17U-jdk-sources_17.0.21.1_2.tar.gz). AI assisted with code, tests and documentation.

## 中文

选择本地 SRT 字幕，设定提前或延后的毫秒数，查看字幕条数、首条时间变化及跳过原因。默认延后 1500 毫秒，00:00:02,000 变为 00:00:03,500。电脑上选择新文件名，安卓上选择文件夹，即可将有效副本导出到一个新 ZIP。全程离线，不改动原文件。

- 支持带编号的 UTF-8 字幕，可有 BOM。一次最多 64 个文件，每个最多 2 MiB，累计最多 8 MiB。请输入 1 至 9 位正整数。格式错误或时间越界时跳过整个文件。
- 界面跟随系统，默认回退到英语。手动切换英语、简体中文、繁体中文或日语后会记住选择。
- Windows 未签名，请完整解压到简单英文路径。macOS 仅作临时签名，未经 Apple 公证。安卓 8–16 安装包已签名。
- 桌面版含 Temurin 运行环境和法律声明。代码、测试和文档使用了 AI 辅助。
