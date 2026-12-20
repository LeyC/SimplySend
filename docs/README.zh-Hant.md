<p align="center"><a href="../README.md">简体中文</a> &ensp; <strong>繁體中文</strong> &ensp; <a href="README.en.md">English</a> &ensp; <a href="README.fr.md">Français</a> &ensp; <a href="README.de.md">Deutsch</a> &ensp; <a href="README.es.md">Español</a> &ensp; <a href="README.ja.md">日本語</a> &ensp; <a href="README.ko.md">한국어</a></p>

<p align="center">
  <picture>
    <source media="(max-width: 620px)" srcset="readme/zh-Hant/compact.webp">
    <img src="readme/zh-Hant/cover.webp" width="100%" alt="簡傳 · SimplySend · Android">
  </picture>
</p>

<p align="center"><strong>手機、電腦連上同一個區域網路，免註冊，電腦免安裝。</strong></p>

<p align="center">
  <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1.apk"><img src="readme/zh-Hant/download.png" width="145" alt="下載 APK · SimplySend 4.0.1"></a>
  <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1-preview.html"><img src="readme/zh-Hant/demo.png" width="145" alt="互動預覽 · HTML"></a>
</p>

<p align="center"><a href="https://github.com/LeyC/SimplySend/releases/tag/v4.0.1">v4.0.1</a> &ensp;·&ensp; Android 8.0+ &ensp;·&ensp; 1.98 MB &ensp;·&ensp; <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SHA256SUMS.txt">SHA-256</a></p>

## 從手機到電腦，只共用選取的資料夾

1. 將兩部裝置連上同一個可信任的區域網路。在手機選擇專用資料夾，點選「開啟共用」。
2. 在電腦瀏覽器輸入手機顯示的完整網址與本次配對碼。
3. 拖入檔案即可上傳，選取檔案即可下載。傳輸完成後，在手機點選「停止共用」。

<p align="center"><img width="100%" src="readme/zh-Hant/feature.webp" alt="手機與電腦 · 從手機到電腦，只共用選取的資料夾"></p>

## 傳完一批相片，再帶上一段文字

用「傳輸紀錄」找到剛收到的相片，用「文字中轉」把文字傳到另一部裝置。想看今天傳了多少資料，可以開啟「流量統計」。

<p align="center"><img width="100%" src="readme/zh-Hant/screens.webp" alt="範例畫面 · 傳完一批相片，再帶上一段文字"></p>

**經常使用多部裝置？** [裝置中心 ↗](https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1-device-center.html)

下載裝置中心，儲存為本機 HTML，加入常用手機的網址。下次共用時開啟此檔案即可檢查連線。

## 使用說明

下載 HTML 後在電腦瀏覽器開啟，頁面使用範例資料。 [使用說明 · 中文](../简传-4.0.1-使用说明.md)

<details>
<summary><b>切換語言</b></summary>

新增繁體中文，支援八種語言。手機、瀏覽器和裝置中心可分別在右上角選擇語言。網頁切換前請先完成傳輸。

</details>

<details>
<summary><b>只想讓對方下載，怎麼設定？</b></summary>

先開啟唯讀模式。共用範圍包含所選目錄與子目錄。HTTP 以明文傳輸，若要加密請啟用 HTTPS 並核對憑證指紋。

</details>

<details>
<summary><b>短網址打不開怎麼辦？</b></summary>

試試手機顯示的備用數字網址，再點選「電腦無法連線？」檢查網路。電腦端中斷連線只會結束該次連線，請在手機停止共用。

</details>

## 建置與原始碼

<details>
<summary><b>從原始碼建置</b></summary>

Windows · PowerShell 7 · JDK 17 · Android SDK Platform 35 · Build Tools 35.0.0

- `JAVA_HOME` → JDK 17
- `ANDROID_HOME` → Android SDK
- `lan.nearbox` · Android 8.0+

```powershell
./build.ps1
```

APK → `build/NearBox.apk`

首次建置會產生本機簽署資料。請勿提交金鑰或密碼，簽章不同的安裝檔通常無法覆蓋正式版。

**裝置中心 · Node.js**

```sh
node device-center.cjs SimplySend-4.0.1-device-center.html
```

歷史標籤依封存的原始碼快照補建，提交日期為整理日期。

</details>

[版本與校驗碼](https://github.com/LeyC/SimplySend/releases/tag/v4.0.1) · [版本記錄](../HISTORY.md) · [開發與測試](../DEVELOPMENT.md) · [封存清單](../archives.json)

---

自有程式碼 © [LeyC](https://github.com/LeyC) · [MIT](../LICENSE) · [第三方授權](../app/src/main/assets/NOTICE.txt) · [libs](../libs/)
