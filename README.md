# CueParcel 1.0.0

**简体中文** · [English](README.en.md) · [繁體中文](README.zh-TW.md) · [日本語](README.ja.md)

CueParcel 可离线批量调整 SRT 字幕时间，预览调整效果后将副本打包为一个 ZIP 文件，原文件保持不变。

[Windows x64](https://github.com/xinlym/cueparcel/releases/download/v1.0.0/CueParcel-windows-x64.zip) · [macOS Apple Silicon](https://github.com/xinlym/cueparcel/releases/download/v1.0.0/CueParcel-macos-arm64.zip) · [macOS Intel](https://github.com/xinlym/cueparcel/releases/download/v1.0.0/CueParcel-macos-x64.zip) · [Android](https://github.com/xinlym/cueparcel/releases/download/v1.0.0/CueParcel-android.apk) · [SHA256SUMS](https://github.com/xinlym/cueparcel/releases/download/v1.0.0/SHA256SUMS)

![CueParcel 桌面版启动界面，尚未选择字幕文件](docs/screens/zh-CN/desktop.png)

<img src="docs/screens/zh-CN/android.png" width="260" alt="CueParcel 安卓版启动界面，尚未选择字幕文件">

## 安装与系统提示

请将下载文件的 SHA-256 校验值与 `SHA256SUMS` 中同名文件的记录进行比对。如果不一致，请删除下载的文件。

- **Windows x64** — 将整个 ZIP 压缩包解压到简单的英文路径，例如 `C:\Apps\CueParcel`，保留目录结构，打开 `CueParcel.exe`。程序未签名，Windows 可能会显示安全警告。
- **macOS** — 根据 Mac 的芯片选择 Apple Silicon 或 Intel 版，解压后打开 CueParcel。应用仅作临时签名，未经 Apple 公证，Gatekeeper 可能会阻止打开。
- **Android 8–16** — 安装已签名的 APK。系统可能会提示你允许从该来源安装应用。选取字幕文件和保存文件夹时，请使用系统文件选择器。

## 调整字幕并导出

1. 点击 **选择 SRT 文件**，选取一个或多个本地 `.srt` 文件。重新选择会替换当前列表。
2. 字幕出现太早就选 **延后**，太晚就选 **提前**。输入 1 至 9 位正整数，单位为毫秒。
3. 逐个核对文件的字幕条数，以及第一条字幕调整前后的开始时间。跳过的文件会显示具体原因。
4. 点击 **导出 ZIP**，将所有符合条件的副本保存到一个压缩包中。电脑上请指定新文件名，安卓上只需选择目标文件夹，应用会自动生成压缩包名称。

### 示例：两集字幕都比对白早 1.5 秒

选中 `episode-01.srt` 和 `episode-02.srt`，保持默认的 **延后** `1500` 毫秒。以其中一条字幕为例，导出前后的时间如下。

| 原时间 | ZIP 中的时间 |
| --- | --- |
| `00:00:02,000 --> 00:00:04,000` | `00:00:03,500 --> 00:00:05,500` |

开始和结束时间都推后了 1.5 秒，字幕仍显示 2 秒。如果两个文件都符合要求，压缩包里就会有两份调整后的字幕。每条字幕移动的时间都一样，因此无法用一次调整解决越播越不同步的问题。

<img src="docs/screens/zh-CN/step-1.png" width="760" alt="提前 3000 毫秒后，第一集被跳过，第二集可导出">

第一集的首条字幕从第 2 秒开始。提前 3000 毫秒后，开始时间早于零，整份文件被跳过。

<img src="docs/screens/zh-CN/step-2.png" width="760" alt="延后 1500 毫秒后，两集首条字幕分别从第 3.5 秒和第 5.5 秒开始">

改为延后 1500 毫秒，两集都可以导出。

## 文件限制与隐私

- 一次最多选择 64 个文件，每个不超过 2 MiB，按选择顺序累计最多读取 8 MiB。超过限制时请分批处理。
- 使用 UTF-8 编码，可带 BOM。每条字幕依次写数字编号、时间行和字幕正文，字幕之间留一空行。时间行格式为 `HH:MM:SS,mmm --> HH:MM:SS,mmm`，结束时间必须晚于开始时间。
- 字幕在本机处理。安卓版不申请网络权限或访问全部存储空间的权限。导出的 ZIP 未加密，副本保留原文、换行符和原有的 BOM。分享压缩包或保存到同步文件夹前，请检查字幕中是否有敏感内容。

## 常见问题

**为什么整个文件都被跳过了？**

只要有一条字幕格式错误，或调整后有时间超出 `00:00:00,000` 至 `99:59:59,999` 的范围，就会跳过整个文件。例如，某条字幕从 `00:00:01,000` 开始，提前 `1500` 毫秒就会早于零。改为提前 `1000` 毫秒，这条字幕就会从零开始。如果是格式错误，请修正 SRT 后重新选择文件。

**遇到重名文件怎么办？**

压缩包内的重名字幕会自动编号，例如 `episode (2).srt`。如果电脑上已经有同名 ZIP，请换个名称。保存失败时，可以改选有写入权限的文件夹。

**切换语言会清空预览吗？**

不会。**语言** 默认设为 **跟随系统**，系统语言不受支持时使用英语。随时可以切换到英语、简体中文、繁体中文或日语。应用会保留当前结果并记住语言选择。

## 从源码离线构建与测试

将 JDK 21 和 Go 加入 `PATH`，将 `ANDROID_HOME` 指向已安装平台 36 和构建工具 36.0.0 的 Android SDK。在仓库根目录运行以下命令。

```sh
./build.sh
```

脚本会运行 `CoreTest`、`SwingTest`、`AndroidCheck` 和 Go 启动器测试。最后一行会输出私有构建目录的路径。该目录位于 `TMPDIR` 下（默认使用 `/tmp`），包含 `CueParcel.jar`、Windows 和 macOS 启动器、`CueParcel-unsigned.apk`（未签名）以及编译好的测试。

单独运行图形界面测试需要支持图形界面的 JDK、Xvfb 和中日韩字体。将变量 `out` 设为上一步输出的目录路径，再运行以下命令。

```sh
xvfb-run -a -s '-screen 0 1280x900x24' java -ea -cp "$out/CueParcel.jar:$out/tests" cueparcel.RobotTest "$out/screenshots"
```

## 许可与说明

桌面版附带 Java 运行环境及其法律声明，可下载 [Eclipse Temurin 17.0.21.1+2 源码](https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.21.1%2B2/OpenJDK17U-jdk-sources_17.0.21.1_2.tar.gz)。CueParcel 1.0.0 未单独声明项目源码的许可证。

代码编写、测试和文档撰写均使用了 AI 辅助。

<p align="center"><img src="docs/support.png" width="480" alt="通过微信或支付宝自愿打赏"><br><a href="https://paypal.me/xinlym">通过 PayPal 自愿打赏</a></p>
