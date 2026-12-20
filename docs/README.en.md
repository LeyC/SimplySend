<p align="center"><a href="../README.md">简体中文</a> &ensp; <a href="README.zh-Hant.md">繁體中文</a> &ensp; <strong>English</strong> &ensp; <a href="README.fr.md">Français</a> &ensp; <a href="README.de.md">Deutsch</a> &ensp; <a href="README.es.md">Español</a> &ensp; <a href="README.ja.md">日本語</a> &ensp; <a href="README.ko.md">한국어</a></p>

<p align="center">
  <picture>
    <source media="(max-width: 620px)" srcset="readme/en/compact.webp">
    <img src="readme/en/cover.webp" width="100%" alt="SimplySend · Android">
  </picture>
</p>

<p align="center"><strong>Send files between Android and a desktop browser on the same local network. No account or desktop app required.</strong></p>

<p align="center">
  <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1.apk"><img src="readme/en/download.png" width="145" alt="Download APK · SimplySend 4.0.1"></a>
  <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1-preview.html"><img src="readme/en/demo.png" width="145" alt="Interactive demo · HTML"></a>
</p>

<p align="center"><a href="https://github.com/LeyC/SimplySend/releases/tag/v4.0.1">v4.0.1</a> &ensp;·&ensp; Android 8.0+ &ensp;·&ensp; 1.98 MB &ensp;·&ensp; <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SHA256SUMS.txt">SHA-256</a></p>

## Share just one folder

1. Connect both devices to the same trusted network. Select a dedicated folder on Android and start sharing.
2. Type the full address from your phone into the desktop browser, then enter the current pairing code.
3. Drop files into the browser to upload or select files to download. When transfers finish, stop sharing on the phone.

<p align="center"><img width="100%" src="readme/en/feature.webp" alt="Phone and desktop · Share just one folder"></p>

## Send a note with those photos

Find a photo in your transfer history, send a caption through Shared text, or check how much data you transferred today.

<p align="center"><img width="100%" src="readme/en/screens.webp" alt="Demo screens · Send a note with those photos"></p>

**More than one device?** [Device Center ↗](https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1-device-center.html)

Save Device Center as a local HTML file and add your phones’ addresses. Open it again to check which devices are available.

## Using the app

Download the HTML file and open it in a desktop browser to explore sample data. [User guide · 中文](../简传-4.0.1-使用说明.md)

<details>
<summary><b>Language settings</b></summary>

Traditional Chinese brings the total to eight languages. Android, the browser and Device Center each have a language menu at the top right. Finish transfers before switching on the web.

</details>

<details>
<summary><b>Can I allow downloads only?</b></summary>

Enable read-only mode first. The selected folder includes its subfolders. HTTP traffic is unencrypted. For encryption, enable HTTPS and verify the certificate fingerprint.

</details>

<details>
<summary><b>What if the short address fails?</b></summary>

Try the numeric address on the phone and use the connection diagnostics. Disconnecting the browser ends that session only. Stop sharing on Android to close access.

</details>

## Build and source

<details>
<summary><b>Build from source</b></summary>

Windows · PowerShell 7 · JDK 17 · Android SDK Platform 35 · Build Tools 35.0.0

- `JAVA_HOME` → JDK 17
- `ANDROID_HOME` → Android SDK
- `lan.nearbox` · Android 8.0+

```powershell
./build.ps1
```

APK → `build/NearBox.apk`

The first build generates local signing credentials. Never commit keys or passwords. A build signed with a different key usually cannot replace the official app.

**Device Center · Node.js**

```sh
node device-center.cjs SimplySend-4.0.1-device-center.html
```

Historical tags were reconstructed from archived source snapshots. Commit dates reflect the import.

</details>

[Release & checksums](https://github.com/LeyC/SimplySend/releases/tag/v4.0.1) · [History](../HISTORY.md) · [Development and testing](../DEVELOPMENT.md) · [Archive manifest](../archives.json)

---

Project code © [LeyC](https://github.com/LeyC) · [MIT](../LICENSE) · [Third-party licenses](../app/src/main/assets/NOTICE.txt) · [libs](../libs/)
