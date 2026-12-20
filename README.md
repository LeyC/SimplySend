<p align="center"><strong>简体中文</strong> &nbsp;·&nbsp; <a href="docs/README.zh-Hant.md">繁體中文</a> &nbsp;·&nbsp; <a href="docs/README.en.md">English</a> &nbsp;·&nbsp; <a href="docs/README.fr.md">Français</a> &nbsp;·&nbsp; <a href="docs/README.de.md">Deutsch</a> &nbsp;·&nbsp; <a href="docs/README.es.md">Español</a> &nbsp;·&nbsp; <a href="docs/README.ja.md">日本語</a> &nbsp;·&nbsp; <a href="docs/README.ko.md">한국어</a></p>

<div align="center">
  <img src="brand/celadon.png" width="88" alt="SimplySend">
  <h1>简传 · SimplySend</h1>
  <p><b>在电脑浏览器里打开手机文件夹，拖入文件就能传。</b></p>
  <p>
    <a href="https://github.com/LeyC/SimplySend/releases/tag/v4.0.0"><img alt="v4.0.0" src="https://img.shields.io/badge/Release-v4.0.0-265ae5?style=flat-square"></a>
    <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-32805b?style=flat-square&amp;logo=android&amp;logoColor=white">
    <a href="LICENSE"><img alt="MIT" src="https://img.shields.io/badge/License-MIT-56647a?style=flat-square"></a>
  </p>
  <p><a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0.apk"><b>下载 APK</b></a> &nbsp; · &nbsp; <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0-preview.html"><b>交互预览</b></a> &nbsp; · &nbsp; <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0-device-center.html"><b>设备中心</b></a> &nbsp; · &nbsp; <a href="https://github.com/LeyC/SimplySend/releases/tag/v4.0.0"><b>版本与校验值</b></a></p>
</div>

## ✨ 功能一览

| 功能 | 用法 |
| :--- | :--- |
| **文件夹共享** | 选定共享范围，开启只读模式后仅允许浏览和下载。 |
| **传输记录** | 在手机上查看最近的传输，点按带箭头的记录打开文件。 |
| **后台提醒** | 按提示检查后台运行设置，减少锁屏后的传输中断。 |

## 📸 界面预览

<p align="center">
  <a href="docs/images/overview.png"><img width="31%" src="docs/images/overview.png" alt="文件夹共享"></a>
  <a href="docs/images/detail.png"><img width="31%" src="docs/images/detail.png" alt="传输记录"></a>
  <a href="docs/images/tools.png"><img width="31%" src="docs/images/tools.png" alt="后台提醒"></a>
</p>
<p align="center"><sub>文件夹共享 · 传输记录 · 后台提醒 &nbsp; / &nbsp; 示例数据 · v4.0.0</sub></p>

## 🚀 快速上手

1. 手机和电脑连接同一可信局域网，选择一个空文件夹并开启共享。
2. 在电脑浏览器输入手机显示的网址和配对码，拖入文件上传。
3. 传完后停止共享。HTTP 为明文传输，如需加密请开启 HTTPS 并核对证书指纹。

> 电脑无需安装客户端。预览使用模拟数据，不会开启共享。

📖 [使用说明 · 中文](简传-4.0.0-使用说明.md)

## 🛠️ 从源码构建

<details>
<summary>Windows · PowerShell 7 · JDK 17 · Android SDK 35</summary>

- Android SDK Platform 35 · Build Tools 35.0.0
- <code>JAVA_HOME</code> → JDK 17 · <code>ANDROID_HOME</code> → Android SDK
- <code>lan.nearbox</code> · Android 8.0+

```powershell
./build.ps1
```

APK → `build/NearBox.apk`

首次构建会生成本地签名材料。请勿提交密钥或密码，签名不同的安装包通常无法覆盖正式版。

**设备中心 · Node.js**

```sh
node device-center.cjs SimplySend.html
```

</details>

## 📚 版本记录

[版本记录](HISTORY.md) · [开发文档](DEVELOPMENT.md) · [归档清单](archives.json)

历史标签由保存的源码快照补录，提交日期为整理日期。

---

自有代码 © LeyC · [MIT](LICENSE)

第三方许可 · [NOTICE](app/src/main/assets/NOTICE.txt) · [libs](libs/)
