<p align="center"><a href="../README.md">简体中文</a> &nbsp;·&nbsp; <a href="README.zh-Hant.md">繁體中文</a> &nbsp;·&nbsp; <strong>English</strong> &nbsp;·&nbsp; <a href="README.fr.md">Français</a> &nbsp;·&nbsp; <a href="README.de.md">Deutsch</a> &nbsp;·&nbsp; <a href="README.es.md">Español</a> &nbsp;·&nbsp; <a href="README.ja.md">日本語</a> &nbsp;·&nbsp; <a href="README.ko.md">한국어</a></p>

<div align="center">
  <img src="../brand/celadon.png" width="88" alt="SimplySend">
  <h1>SimplySend</h1>
  <p><b>Open a phone folder in your desktop browser and drop files into it.</b></p>
  <p>
    <a href="https://github.com/LeyC/SimplySend/releases/tag/v4.0.0"><img alt="v4.0.0" src="https://img.shields.io/badge/Release-v4.0.0-265ae5?style=flat-square"></a>
    <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-32805b?style=flat-square&amp;logo=android&amp;logoColor=white">
    <a href="../LICENSE"><img alt="MIT" src="https://img.shields.io/badge/License-MIT-56647a?style=flat-square"></a>
  </p>
  <p><a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0.apk"><b>Download APK</b></a> &nbsp; · &nbsp; <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0-preview.html"><b>Interactive demo</b></a> &nbsp; · &nbsp; <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0-device-center.html"><b>Device Center</b></a> &nbsp; · &nbsp; <a href="https://github.com/LeyC/SimplySend/releases/tag/v4.0.0"><b>Release & checksums</b></a></p>
</div>

## ✨ Features

| Feature | How it works |
| :--- | :--- |
| **Folder sharing** | Choose what to share. Read-only access lets others browse and download only. |
| **Transfer history** | Review recent transfers on your phone. Tap an entry with an arrow to open the file. |
| **Background alerts** | Follow the prompts to check background settings and reduce interruptions when the screen locks. |

## 📸 Screenshots

<p align="center">
  <a href="../docs/images/overview.png"><img width="31%" src="../docs/images/overview.png" alt="Folder sharing"></a>
  <a href="../docs/images/detail.png"><img width="31%" src="../docs/images/detail.png" alt="Transfer history"></a>
  <a href="../docs/images/tools.png"><img width="31%" src="../docs/images/tools.png" alt="Background alerts"></a>
</p>
<p align="center"><sub>Folder sharing · Transfer history · Background alerts &nbsp; / &nbsp; Sample data · v4.0.0</sub></p>

## 🚀 Get started

1. Connect both devices to the same trusted LAN. Pick an empty folder and start sharing.
2. Enter the address and pairing code shown on the phone in your desktop browser. Drag files in to upload.
3. Stop sharing when done. HTTP sends data in plain text. For encryption, enable HTTPS and verify the certificate fingerprint.

> No desktop app required. The demo simulates sharing without opening a connection.

📖 [User guide · 中文](../简传-4.0.0-使用说明.md)

## 🛠️ Build from source

<details>
<summary>Windows · PowerShell 7 · JDK 17 · Android SDK 35</summary>

- Android SDK Platform 35 · Build Tools 35.0.0
- <code>JAVA_HOME</code> → JDK 17 · <code>ANDROID_HOME</code> → Android SDK
- <code>lan.nearbox</code> · Android 8.0+

```powershell
./build.ps1
```

APK → `build/NearBox.apk`

The first build generates local signing credentials. Never commit keys or passwords. A build signed with a different key usually cannot replace the official app.

**Device Center · Node.js**

```sh
node device-center.cjs SimplySend.html
```

</details>

## 📚 History

[History](../HISTORY.md) · [Developer notes](../DEVELOPMENT.md) · [Archive manifest](../archives.json)

Historical tags were reconstructed from archived source snapshots. Commit dates reflect the import.

---

Project code © LeyC · [MIT](../LICENSE)

Third-party licenses · [NOTICE](../app/src/main/assets/NOTICE.txt) · [libs](../libs/)
