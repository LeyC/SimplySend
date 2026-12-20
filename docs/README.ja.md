<p align="center"><a href="../README.md">简体中文</a> &ensp; <a href="README.zh-Hant.md">繁體中文</a> &ensp; <a href="README.en.md">English</a> &ensp; <a href="README.fr.md">Français</a> &ensp; <a href="README.de.md">Deutsch</a> &ensp; <a href="README.es.md">Español</a> &ensp; <strong>日本語</strong> &ensp; <a href="README.ko.md">한국어</a></p>

<p align="center">
  <picture>
    <source media="(max-width: 620px)" srcset="readme/ja/compact.webp">
    <img src="readme/ja/cover.webp" width="100%" alt="SimplySend · Android">
  </picture>
</p>

<p align="center"><strong>同じ LAN 内の Android とパソコンのブラウザでファイルを送受信。アカウントもパソコンへのインストールも不要です。</strong></p>

<p align="center">
  <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1.apk"><img src="readme/ja/download.png" width="145" alt="APK をダウンロード · SimplySend 4.0.1"></a>
  <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1-preview.html"><img src="readme/ja/demo.png" width="145" alt="操作デモ · HTML"></a>
</p>

<p align="center"><a href="https://github.com/LeyC/SimplySend/releases/tag/v4.0.1">v4.0.1</a> &ensp;·&ensp; Android 8.0+ &ensp;·&ensp; 1.98 MB &ensp;·&ensp; <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SHA256SUMS.txt">SHA-256</a></p>

## 必要なフォルダだけ共有

1. 信頼できる同じ LAN に接続し、スマートフォンで専用フォルダを選んで共有を開始します。
2. スマートフォンに表示された URL とペアリングコードをブラウザに入力します。
3. ファイルをドラッグしてアップロード、選択してダウンロードできます。転送後はスマートフォンで共有を停止してください。

<p align="center"><img width="100%" src="readme/ja/feature.webp" alt="スマートフォンとパソコン · 必要なフォルダだけ共有"></p>

## 写真にひと言添える

転送履歴から写真を開き、テキスト共有で説明を送れます。その日の通信量も確認できます。

<p align="center"><img width="100%" src="readme/ja/screens.webp" alt="表示例 · 写真にひと言添える"></p>

**複数の端末を使う場合は？** [デバイスセンター ↗](https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1-device-center.html)

デバイスセンターを HTML として保存し、各端末の URL を登録します。次回はそのファイルを開いて接続状態を確認できます。

## 使い方

HTML ファイルをダウンロードし、パソコンのブラウザでサンプルをご覧ください。 [使い方 · 中文](../简传-4.0.1-使用说明.md)

<details>
<summary><b>言語の変更</b></summary>

繁体字中国語が加わり、8 言語に対応しました。 スマートフォン、ブラウザ、デバイスセンターの右上で個別に選べます。転送が終わってから切り替えてください。

</details>

<details>
<summary><b>ダウンロードだけ許可するには？</b></summary>

読み取り専用に設定します。サブフォルダも共有されます。HTTP は平文のため、暗号化する場合は HTTPS を有効にし証明書のフィンガープリントを確認してください。

</details>

<details>
<summary><b>短い URL が開かないときは？</b></summary>

数字の URL と接続診断をお試しください。ブラウザの切断で終了するのはそのセッションだけです。Android 側で共有を停止してください。

</details>

## ビルドとソース

<details>
<summary><b>ソースからビルド</b></summary>

Windows · PowerShell 7 · JDK 17 · Android SDK Platform 35 · Build Tools 35.0.0

- `JAVA_HOME` → JDK 17
- `ANDROID_HOME` → Android SDK
- `lan.nearbox` · Android 8.0+

```powershell
./build.ps1
```

APK → `build/NearBox.apk`

初回ビルドで署名鍵が生成されます。鍵やパスワードはコミットしないでください。署名が異なる場合、通常は公式版を上書きできません。

**デバイスセンター · Node.js**

```sh
node device-center.cjs SimplySend-4.0.1-device-center.html
```

過去のタグは保存済みのソースから復元しています。コミット日は取り込み日です。

</details>

[リリースとチェックサム](https://github.com/LeyC/SimplySend/releases/tag/v4.0.1) · [変更履歴](../HISTORY.md) · [開発とテスト](../DEVELOPMENT.md) · [アーカイブ一覧](../archives.json)

---

独自コード © [LeyC](https://github.com/LeyC) · [MIT](../LICENSE) · [サードパーティのライセンス](../app/src/main/assets/NOTICE.txt) · [libs](../libs/)
