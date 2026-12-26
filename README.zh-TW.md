# CueParcel 1.0.0

[简体中文](README.md) · [English](README.en.md) · **繁體中文** · [日本語](README.ja.md)

CueParcel 可離線批次調整 SRT 字幕的顯示時間，讓你先預覽調整結果，再將副本匯出成一個 ZIP 壓縮檔，原始檔案會保持不變。

[Windows x64](https://github.com/xinlym/cueparcel/releases/download/v1.0.0/CueParcel-windows-x64.zip) · [macOS Apple Silicon](https://github.com/xinlym/cueparcel/releases/download/v1.0.0/CueParcel-macos-arm64.zip) · [macOS Intel](https://github.com/xinlym/cueparcel/releases/download/v1.0.0/CueParcel-macos-x64.zip) · [Android](https://github.com/xinlym/cueparcel/releases/download/v1.0.0/CueParcel-android.apk) · [SHA256SUMS](https://github.com/xinlym/cueparcel/releases/download/v1.0.0/SHA256SUMS)

![CueParcel 電腦版啟動畫面，尚未選取字幕檔](docs/screens/zh-TW/desktop.png)

<img src="docs/screens/zh-TW/android.png" width="260" alt="Android 版 CueParcel 剛開啟時的畫面，尚未選取字幕檔">

## 安裝與系統警告

下載後，請對照 `SHA256SUMS` 中相同檔名的紀錄，確認檔案的 SHA-256 雜湊值相符。若不相符，請刪除下載的檔案。

- **Windows x64** — 將 ZIP 完整解壓縮到簡短的英文路徑，例如 `C:\Apps\CueParcel`。請保留原有的資料夾結構，再開啟 `CueParcel.exe`。執行檔未經數位簽署，Windows 可能會顯示安全性警告。
- **macOS** — 依照 Mac 搭載的晶片下載 Apple Silicon 或 Intel 版，解壓縮後開啟 CueParcel。應用程式僅有臨時簽章，未經 Apple 公證，Gatekeeper 可能會阻擋執行。
- **Android 8–16** — 安裝已簽署的 APK。系統可能會詢問是否允許從這個來源安裝應用程式。請透過系統的檔案挑選器選取字幕檔和要儲存的資料夾。

## 調整字幕時間並匯出

1. 按一下 **選擇 SRT 檔案**，選取裝置上的一或多個 `.srt` 檔案。重新選取時，整份清單會換成這次選取的檔案。
2. 字幕比對白早出現就選 **延後**，比對白晚出現就選 **提前**。請輸入 1 到 9 位數的正整數，單位為毫秒。
3. 逐一確認各檔案的字幕則數，以及第一則字幕調整前後的開始時間。若有檔案遭略過，清單會列出原因。
4. 按一下 **匯出 ZIP**，將所有可匯出的副本存成一個壓縮檔。電腦版請指定新的檔名，Android 版只要選取目的資料夾，應用程式就會自動為壓縮檔命名。

### 範例：兩集的字幕都比對白早了 1.5 秒

選取 `episode-01.srt` 和 `episode-02.srt`，沿用預設值 **延後** `1500` 毫秒。以下是其中一則字幕的時間變化。

| 原始字幕檔 | 匯出後的字幕檔 |
| --- | --- |
| `00:00:02,000 --> 00:00:04,000` | `00:00:03,500 --> 00:00:05,500` |

開始和結束時間都往後移了 1.5 秒，這則字幕依然顯示 2 秒。兩個檔案都通過檢查的話，解壓縮後就會看到兩集調整過的字幕。由於每則字幕移動的時間相同，若字幕和對白的時間差愈來愈大，單次調整無法讓整集都同步。

<img src="docs/screens/zh-TW/step-1.png" width="760" alt="提前 3000 毫秒後，第一集被略過，第二集可匯出">

第一集的首則字幕從第 2 秒開始。提前 3000 毫秒後，開始時間變成負值，因此整個字幕檔都會被略過。

<img src="docs/screens/zh-TW/step-2.png" width="760" alt="延後 1500 毫秒後，兩集的首則字幕分別在第 3.5 秒和第 5.5 秒出現">

改成延後 1500 毫秒，兩集的字幕就都能匯出。

## 檔案限制與隱私權

- 一次最多選取 64 個檔案，每個檔案上限為 2 MiB，依選取順序合計最多讀取 8 MiB。超過上限時，請分批處理。
- 請使用 UTF-8 編碼，可含 BOM。每則字幕依序包含數字編號、時間軸和字幕文字，兩則字幕之間要空一行。時間軸的格式為 `HH:MM:SS,mmm --> HH:MM:SS,mmm`，結束時間須晚於開始時間。
- 字幕只在裝置上處理。Android 版不會要求網路連線或存取所有檔案的權限。匯出的 ZIP 未加密，副本會保留字幕原文、換行字元和原有的 BOM。分享壓縮檔或存到會同步至雲端的資料夾前，請先確認內容是否涉及隱私。

## 常見問題

**為什麼整個字幕檔都被略過了？**

只要有一則字幕的格式不符，或調整後的時間超出 `00:00:00,000` 到 `99:59:59,999` 的範圍，就會略過整個檔案。舉例來說，從 `00:00:01,000` 開始的字幕若提前 `1500` 毫秒，開始時間就會變成負值。改成提前 `1000` 毫秒，這則字幕就會從影片開頭開始。若是格式有誤，請修正後重新選取該檔案。

**檔名重複時會怎麼處理？**

壓縮檔內的同名字幕會自動加上編號，例如 `episode (2).srt`。若電腦上已有同名的 ZIP，請另取檔名。若無法儲存，請改選有寫入權限的資料夾。

**切換語言後需要重新選取檔案嗎？**

不需要。**語言** 預設為 **跟隨系統**，若不支援系統語言，就會顯示英文。你可以隨時切換為英文、簡體中文、繁體中文或日文。CueParcel 會保留目前的預覽結果，並記住你的語言偏好。

## 從原始碼離線建置與測試

將 JDK 21 和 Go 加入 `PATH`，並將 `ANDROID_HOME` 設為 Android SDK 的安裝路徑。請先安裝 Android SDK 平台 36 和建置工具 36.0.0，再於專案根目錄執行下列指令。

```sh
./build.sh
```

建置指令碼會執行 `CoreTest`、`SwingTest`、`AndroidCheck` 和 Go 啟動程式的測試。最後一行會列出專用的輸出目錄路徑，位於 `TMPDIR` 下（預設為 `/tmp`）。目錄內含 `CueParcel.jar`、Windows 和 macOS 啟動程式、未簽署的 `CueParcel-unsigned.apk`，以及編譯完成的測試程式。

若要另外執行圖形介面測試，請備妥支援圖形介面的 JDK、Xvfb 和中日韓字型。將變數 `out` 設為上一步列出的目錄路徑，再執行下列指令。

```sh
xvfb-run -a -s '-screen 0 1280x900x24' java -ea -cp "$out/CueParcel.jar:$out/tests" cueparcel.RobotTest "$out/screenshots"
```

## 授權與說明

電腦版隨附 Java 執行環境及其法律聲明，可下載 [Eclipse Temurin 17.0.21.1+2 原始碼](https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.21.1%2B2/OpenJDK17U-jdk-sources_17.0.21.1_2.tar.gz)。CueParcel 1.0.0 未另行列出專案原始碼的授權條款。

程式開發、測試與文件撰寫皆有使用 AI 輔助。

<p align="center"><img src="docs/support.png" width="480" alt="透過微信支付或支付寶自願贊助"><br><a href="https://paypal.me/xinlym">透過 PayPal 自願贊助</a></p>
