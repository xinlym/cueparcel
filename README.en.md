# CueParcel 1.0.0

[简体中文](README.md) · **English** · [繁體中文](README.zh-TW.md) · [日本語](README.ja.md)

With CueParcel, you can shift and preview the timing of multiple SRT files offline, then save the adjusted copies in one ZIP without changing the originals.

[Windows x64](https://github.com/xinlym/cueparcel/releases/download/v1.0.0/CueParcel-windows-x64.zip) · [macOS Apple Silicon](https://github.com/xinlym/cueparcel/releases/download/v1.0.0/CueParcel-macos-arm64.zip) · [macOS Intel](https://github.com/xinlym/cueparcel/releases/download/v1.0.0/CueParcel-macos-x64.zip) · [Android](https://github.com/xinlym/cueparcel/releases/download/v1.0.0/CueParcel-android.apk) · [SHA256SUMS](https://github.com/xinlym/cueparcel/releases/download/v1.0.0/SHA256SUMS)

![CueParcel desktop window with a preview of subtitle timing changes](docs/desktop.png)

<img src="docs/android.png" width="260" alt="CueParcel subtitle timing preview on Android">

## Install

Compare the SHA-256 checksum of your download with the entry for the same filename in `SHA256SUMS`. If they differ, discard the download.

- **Windows x64** — Extract the entire ZIP to a short path using English letters, such as `C:\Apps\CueParcel`. Keep the files together and open `CueParcel.exe`. Windows may warn you because the executable is unsigned.
- **macOS** — Choose Apple Silicon or Intel to match your Mac, unzip the archive, and open CueParcel. The app has an ad hoc signature and has not been notarized by Apple. Gatekeeper may block it.
- **Android 8–16** — Install the signed APK. Android may ask you to allow installation from the app you used to open it. Use the system picker to select subtitles and a destination folder.

## Adjust and export subtitles

1. Click **Choose SRT files** and select one or more local `.srt` files. Each new selection replaces the list.
2. If the subtitles appear too soon, choose **Later**. If they appear too late, choose **Earlier**. Enter a positive whole number of milliseconds using 1–9 digits.
3. Check the cue count and the first start time before and after the shift for each file. The preview also shows why a file was skipped.
4. Choose **Export ZIP** to save all valid copies together. On desktop, enter a new filename. On Android, select a folder and CueParcel generates the ZIP name.

### Example — subtitles appear 1.5 seconds too soon

Select `episode-01.srt` and `episode-02.srt` and keep the default **Later** setting of `1500` milliseconds. A cue in either file would change as follows.

| Original timing | Timing in the ZIP |
| --- | --- |
| `00:00:02,000 --> 00:00:04,000` | `00:00:03,500 --> 00:00:05,500` |

Both ends move by 1.5 seconds, so the cue still lasts two seconds. If both files pass the checks, the ZIP contains both adjusted files. The same offset applies throughout each file, so it cannot correct a delay that grows during playback.

<img src="docs/step-1.png" width="760" alt="Simplified Chinese interface showing episode 1 skipped and episode 2 ready after a 3000 ms shift earlier">

Moving the subtitles 3000 ms earlier puts the first cue of episode 1 before zero, so CueParcel skips that file (Simplified Chinese interface).

<img src="docs/step-2.png" width="760" alt="Simplified Chinese interface showing both episodes ready, with the first cues starting at 3.5 and 5.5 seconds">

Choose **Later** and enter 1500 ms. Both episodes are now ready to export (Simplified Chinese interface).

## File limits and privacy

- Select up to 64 files, each at most 2 MiB. CueParcel reads up to 8 MiB per batch in selection order. Split larger batches into smaller groups.
- Use UTF-8 with or without a BOM. Each cue needs a numeric index, a timing line in the form `HH:MM:SS,mmm --> HH:MM:SS,mmm`, and subtitle text. Leave a blank line between cues. The end must follow the start.
- Processing stays on your device. The Android app requests neither network access nor broad storage access. The ZIP is unencrypted and preserves subtitle text, the original line endings, and any BOM. Check its contents before sharing it or saving it to a synced folder.

## Frequently asked questions

**Why was an entire file skipped?**

One malformed cue or one shifted time outside `00:00:00,000`–`99:59:59,999` is enough to skip the file. For example, moving a cue that starts at `00:00:01,000` earlier by `1500` milliseconds would take it below zero. Reduce the shift to `1000` milliseconds to start it at zero. For a formatting error, fix the SRT and select it again.

**What happens if two files have the same name?**

Inside the ZIP, duplicates get a number such as `episode (2).srt`. On desktop, if the ZIP itself already exists, choose another name. If saving fails, try another writable folder.

**Can I change the language without starting over?**

Yes. **Language** defaults to **Automatic**, which follows the system and falls back to English. Switch to English, Simplified Chinese, Traditional Chinese, or Japanese at any time. CueParcel keeps the current results and remembers your choice.

## Build and test offline

Put JDK 21 and Go on `PATH`. Set `ANDROID_HOME` to an Android SDK with platform 36 and Build Tools 36.0.0. From the repository root, run

```sh
./build.sh
```

The script runs `CoreTest`, `SwingTest`, `AndroidCheck`, and the Go launcher tests. The last line prints the private output directory under `TMPDIR` (default `/tmp`). It contains `CueParcel.jar`, the Windows and macOS launchers, `CueParcel-unsigned.apk`, and the compiled tests.

For the separate UI test, use a graphical JDK, Xvfb, and CJK fonts. Set the shell variable `out` to the directory printed above, then run

```sh
xvfb-run -a -s '-screen 0 1280x900x24' java -ea -cp "$out/CueParcel.jar:$out/tests" cueparcel.RobotTest "$out/screenshots"
```

## Licensing and acknowledgments

The desktop downloads include a Java runtime and its legal notices. [Eclipse Temurin 17.0.21.1+2 source](https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.21.1%2B2/OpenJDK17U-jdk-sources_17.0.21.1_2.tar.gz). CueParcel 1.0.0 does not specify a separate license for its own source code.

AI assisted with implementation, tests, and documentation.

<p align="center"><img src="docs/support.png" width="480" alt="Optional donations via WeChat Pay or Alipay"><br><a href="https://paypal.me/xinlym">Make an optional donation via PayPal</a></p>
