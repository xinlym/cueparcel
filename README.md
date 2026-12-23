# CueParcel 1.0.0

[Windows x64](https://github.com/xinlym/cueparcel/releases/download/v1.0.0/CueParcel-windows-x64.zip) · [macOS Apple silicon](https://github.com/xinlym/cueparcel/releases/download/v1.0.0/CueParcel-macos-arm64.zip) · [macOS Intel](https://github.com/xinlym/cueparcel/releases/download/v1.0.0/CueParcel-macos-x64.zip) · [Android](https://github.com/xinlym/cueparcel/releases/download/v1.0.0/CueParcel-android.apk)

Shift a batch of SRT subtitles offline. Preview the first timestamp in each file, then save the valid copies together in a new ZIP. Originals stay untouched.

![CueParcel desktop preview](docs/desktop.png)

## Shift subtitles

1. Choose one or more local `.srt` files. A new selection replaces the list.
2. If subtitles appear too soon, choose **Later**. If they appear too late, choose **Earlier**. Enter a positive whole number of milliseconds using 1–9 digits. The default **Later 1500** moves `00:00:02,000` → `00:00:03,500`. Every start and end moves by the same amount.
3. Review the cue counts and skipped files. Adjust the shift to fix a time outside the allowed range. Choose **Export ZIP**, then a new filename on desktop or a destination folder on Android. Duplicate names inside the ZIP get a number.

**Limits** — Up to 64 files, 2 MiB each, 8 MiB total read in selection order. Use numbered UTF-8 SRT blocks with a blank line between cues. A BOM is optional. Times must use `HH:MM:SS,mmm --> HH:MM:SS,mmm` with the end after the start. An invalid block or a shifted time outside 00:00:00,000–99:59:59,999 skips that entire file. Text, BOM and line endings are preserved.

The language selector follows the system by default, with English fallback. You can switch to English, Simplified Chinese, Traditional Chinese or Japanese without clearing results. CueParcel remembers the choice.

<img src="docs/android.png" width="320" alt="CueParcel on Android">

## Install

- **Windows x64** — Unsigned. Extract the entire ZIP to a simple English path such as `C:\Apps\CueParcel` and open `CueParcel.exe`. Keep the bundled files together.
- **macOS** — Choose Apple silicon or Intel, unzip and open CueParcel. The app is signed ad hoc and is not notarized. Gatekeeper may block it.
- **Android 8–16** — Install the signed APK. Choose files and a folder with the system picker. No broad storage or network permission is requested.

Desktop packages include a Java runtime and its legal notices. [Eclipse Temurin 17.0.21.1+2 source](https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.21.1%2B2/OpenJDK17U-jdk-sources_17.0.21.1_2.tar.gz). AI assisted with implementation, tests and documentation.

## Build offline

Put JDK 21 and Go on PATH, and set ANDROID_HOME to an SDK with platform 36 and build tools 36.0.0. Run `./build.sh`. The last line gives the private output directory under TMPDIR containing the JAR, launchers, unsigned APK and compiled tests. To run the separate UI test with a graphical JDK, Xvfb and CJK fonts, set `out` to that directory and run

```sh
xvfb-run -a -s '-screen 0 1280x900x24' java -ea -cp "$out/CueParcel.jar:$out/tests" cueparcel.RobotTest "$out/screenshots"
```

## 中文

CueParcel 可离线批量调整 SRT 字幕时间。每个文件都会显示字幕条数和第一条字幕调整前后的时间，或跳过的原因。原文件保持不变。

1. 选择一个或多个本地 `.srt` 文件。重新选择会替换列表。
2. 字幕出现太早就选**延后**，太晚就选**提前**。输入 1 到 9 位正整数，单位为毫秒。默认延后 1500 毫秒，`00:00:02,000` 会变为 `00:00:03,500`。每条字幕的起止时间同步移动。
3. 核对预览后点**导出 ZIP**。电脑上指定新文件名，安卓上选择目标文件夹。所有有效副本会存入一个新压缩包，重名文件自动编号。

一次最多选择 64 个文件，每个不超过 2 MiB，按选择顺序累计读取最多 8 MiB。请使用带编号的 UTF-8 SRT，允许 BOM，字幕块之间留空行。结束时间须晚于开始时间。格式错误或调整后超出 00:00:00,000–99:59:59,999 的文件会整份跳过。保留原文、BOM 和换行符。

界面默认跟随系统，不支持的语言回退到英语。可随时切换英语、简体中文、繁体中文或日语，保留当前结果并记住语言选择。

Windows 版未签名，请完整解压到简单英文路径后打开 `CueParcel.exe`。macOS 请按芯片选择版本，应用仅作临时签名，未经 Apple 公证，系统可能阻止打开。安卓 8–16 请安装已签名的 APK。桌面版附带 Temurin 运行环境及法律声明。代码、测试和文档使用了 AI 辅助。

<p align="center"><img src="docs/support.png" width="480" alt="微信或支付宝自愿打赏"><br><a href="https://paypal.me/xinlym">Support via PayPal · 自愿打赏</a></p>
