<p align="center"><a href="../README.md">简体中文</a> &nbsp;·&nbsp; <strong>繁體中文</strong> &nbsp;·&nbsp; <a href="README.en.md">English</a> &nbsp;·&nbsp; <a href="README.fr.md">Français</a> &nbsp;·&nbsp; <a href="README.de.md">Deutsch</a> &nbsp;·&nbsp; <a href="README.es.md">Español</a> &nbsp;·&nbsp; <a href="README.ja.md">日本語</a> &nbsp;·&nbsp; <a href="README.ko.md">한국어</a></p>

<div align="center">
  <img src="../brand/celadon.png" width="88" alt="SimplySend">
  <h1>簡傳 · SimplySend</h1>
  <p><b>在電腦瀏覽器開啟手機資料夾，拖入檔案即可傳送。</b></p>
  <p>
    <a href="https://github.com/LeyC/SimplySend/releases/tag/v4.0.0"><img alt="v4.0.0" src="https://img.shields.io/badge/Release-v4.0.0-265ae5?style=flat-square"></a>
    <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-32805b?style=flat-square&amp;logo=android&amp;logoColor=white">
    <a href="../LICENSE"><img alt="MIT" src="https://img.shields.io/badge/License-MIT-56647a?style=flat-square"></a>
  </p>
  <p><a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0.apk"><b>下載 APK</b></a> &nbsp; · &nbsp; <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0-preview.html"><b>互動預覽</b></a> &nbsp; · &nbsp; <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0-device-center.html"><b>裝置中心</b></a> &nbsp; · &nbsp; <a href="https://github.com/LeyC/SimplySend/releases/tag/v4.0.0"><b>版本與校驗碼</b></a></p>
</div>

## ✨ 功能一覽

| 功能 | 用法 |
| :--- | :--- |
| **資料夾共享** | 選擇共享範圍，唯讀模式僅允許瀏覽與下載。 |
| **傳輸記錄** | 在手機查看最近的傳輸，點選有箭頭的記錄開啟檔案。 |
| **背景執行提醒** | 依提示檢查背景執行設定，減少鎖定螢幕後的傳輸中斷。 |

## 📸 介面預覽

<p align="center">
  <a href="../docs/images/overview.png"><img width="31%" src="../docs/images/overview.png" alt="資料夾共享"></a>
  <a href="../docs/images/detail.png"><img width="31%" src="../docs/images/detail.png" alt="傳輸記錄"></a>
  <a href="../docs/images/tools.png"><img width="31%" src="../docs/images/tools.png" alt="背景執行提醒"></a>
</p>
<p align="center"><sub>資料夾共享 · 傳輸記錄 · 背景執行提醒 &nbsp; / &nbsp; 範例資料 · v4.0.0</sub></p>

## 🚀 快速上手

1. 手機和電腦連上同一個可信任的區域網路，選擇空資料夾並開啟共享。
2. 在電腦瀏覽器輸入手機顯示的網址和配對碼，拖入檔案上傳。
3. 完成後停止共享。HTTP 以明文傳輸，需要加密時請開啟 HTTPS 並核對憑證指紋。

> 電腦無須安裝用戶端。預覽使用模擬資料，不會開啟共享。

📖 [使用說明 · 中文](../简传-4.0.0-使用说明.md)

## 🛠️ 從原始碼建置

<details>
<summary>Windows · PowerShell 7 · JDK 17 · Android SDK 35</summary>

- Android SDK Platform 35 · Build Tools 35.0.0
- <code>JAVA_HOME</code> → JDK 17 · <code>ANDROID_HOME</code> → Android SDK
- <code>lan.nearbox</code> · Android 8.0+

```powershell
./build.ps1
```

APK → `build/NearBox.apk`

首次建置會產生本機簽署資料。請勿提交金鑰或密碼，簽章不同的安裝檔通常無法覆蓋正式版。

**裝置中心 · Node.js**

```sh
node device-center.cjs SimplySend.html
```

</details>

## 📚 版本記錄

[版本記錄](../HISTORY.md) · [開發文件](../DEVELOPMENT.md) · [封存清單](../archives.json)

歷史標籤依封存的原始碼快照補建，提交日期為整理日期。

---

自有程式碼 © LeyC · [MIT](../LICENSE)

第三方授權 · [NOTICE](../app/src/main/assets/NOTICE.txt) · [libs](../libs/)
