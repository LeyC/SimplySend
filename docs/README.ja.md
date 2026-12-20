<p align="center"><a href="../README.md">简体中文</a> &nbsp;·&nbsp; <a href="README.zh-Hant.md">繁體中文</a> &nbsp;·&nbsp; <a href="README.en.md">English</a> &nbsp;·&nbsp; <a href="README.fr.md">Français</a> &nbsp;·&nbsp; <a href="README.de.md">Deutsch</a> &nbsp;·&nbsp; <a href="README.es.md">Español</a> &nbsp;·&nbsp; <strong>日本語</strong> &nbsp;·&nbsp; <a href="README.ko.md">한국어</a></p>

<div align="center">
  <img src="../brand/celadon.png" width="88" alt="SimplySend">
  <h1>SimplySend</h1>
  <p><b>パソコンのブラウザでスマートフォンのフォルダを開き、ファイルをドラッグして転送。</b></p>
  <p>
    <a href="https://github.com/LeyC/SimplySend/releases/tag/v4.0.0"><img alt="v4.0.0" src="https://img.shields.io/badge/Release-v4.0.0-265ae5?style=flat-square"></a>
    <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-32805b?style=flat-square&amp;logo=android&amp;logoColor=white">
    <a href="../LICENSE"><img alt="MIT" src="https://img.shields.io/badge/License-MIT-56647a?style=flat-square"></a>
  </p>
  <p><a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0.apk"><b>APK をダウンロード</b></a> &nbsp; · &nbsp; <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0-preview.html"><b>操作デモ</b></a> &nbsp; · &nbsp; <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0-device-center.html"><b>デバイスセンター</b></a> &nbsp; · &nbsp; <a href="https://github.com/LeyC/SimplySend/releases/tag/v4.0.0"><b>リリースとチェックサム</b></a></p>
</div>

## ✨ 主な機能

| 機能 | 使い方 |
| :--- | :--- |
| **フォルダ共有** | 共有範囲を選べます。読み取り専用では閲覧とダウンロードのみ可能です。 |
| **転送履歴** | スマートフォンで矢印のある履歴をタップするとファイルが開きます。 |
| **バックグラウンド動作の案内** | 案内に従って設定を確認し、画面ロック時の転送中断を防ぎます。 |

## 📸 画面イメージ

<p align="center">
  <a href="../docs/images/overview.png"><img width="31%" src="../docs/images/overview.png" alt="フォルダ共有"></a>
  <a href="../docs/images/detail.png"><img width="31%" src="../docs/images/detail.png" alt="転送履歴"></a>
  <a href="../docs/images/tools.png"><img width="31%" src="../docs/images/tools.png" alt="バックグラウンド動作の案内"></a>
</p>
<p align="center"><sub>フォルダ共有 · 転送履歴 · バックグラウンド動作の案内 &nbsp; / &nbsp; サンプルデータ · v4.0.0</sub></p>

## 🚀 使い始めるには

1. 両端末を同じ信頼できる LAN に接続し、空のフォルダを共有します。
2. スマートフォンに表示された URL とペアリングコードをパソコンのブラウザに入力し、ファイルをドラッグします。
3. 転送後は共有を停止します。HTTP は平文で送信します。暗号化するには HTTPS を有効にし、証明書のフィンガープリントを確認してください。

> パソコンへのインストールは不要です。デモでは実際の共有は開始されません。

📖 [使い方 · 中文](../简传-4.0.0-使用说明.md)

## 🛠️ ソースからビルド

<details>
<summary>Windows · PowerShell 7 · JDK 17 · Android SDK 35</summary>

- Android SDK Platform 35 · Build Tools 35.0.0
- <code>JAVA_HOME</code> → JDK 17 · <code>ANDROID_HOME</code> → Android SDK
- <code>lan.nearbox</code> · Android 8.0+

```powershell
./build.ps1
```

APK → `build/NearBox.apk`

初回ビルドで署名鍵が生成されます。鍵やパスワードはコミットしないでください。署名が異なる場合、通常は公式版を上書きできません。

**デバイスセンター · Node.js**

```sh
node device-center.cjs SimplySend.html
```

</details>

## 📚 変更履歴

[変更履歴](../HISTORY.md) · [開発資料](../DEVELOPMENT.md) · [アーカイブ一覧](../archives.json)

過去のタグは保存済みのソースから復元しています。コミット日は取り込み日です。

---

独自コード © LeyC · [MIT](../LICENSE)

サードパーティのライセンス · [NOTICE](../app/src/main/assets/NOTICE.txt) · [libs](../libs/)
