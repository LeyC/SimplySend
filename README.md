<p align="center"><strong>简体中文</strong> &ensp; <a href="docs/README.zh-Hant.md">繁體中文</a> &ensp; <a href="docs/README.en.md">English</a> &ensp; <a href="docs/README.fr.md">Français</a> &ensp; <a href="docs/README.de.md">Deutsch</a> &ensp; <a href="docs/README.es.md">Español</a> &ensp; <a href="docs/README.ja.md">日本語</a> &ensp; <a href="docs/README.ko.md">한국어</a></p>

<p align="center">
  <picture>
    <source media="(max-width: 620px)" srcset="docs/readme/zh/compact.webp">
    <img src="docs/readme/zh/cover.webp" width="100%" alt="简传 · SimplySend · Android">
  </picture>
</p>

<p align="center"><strong>手机、电脑连上同一局域网，免注册，电脑免安装。</strong></p>

<p align="center">
  <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1.apk"><img src="docs/readme/zh/download.png" width="145" alt="下载 APK · SimplySend 4.0.1"></a>
  <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1-preview.html"><img src="docs/readme/zh/demo.png" width="145" alt="交互预览 · HTML"></a>
</p>

<p align="center"><a href="https://github.com/LeyC/SimplySend/releases/tag/v4.0.1">v4.0.1</a> &ensp;·&ensp; Android 8.0+ &ensp;·&ensp; 1.98 MB &ensp;·&ensp; <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SHA256SUMS.txt">SHA-256</a></p>

## 从手机到电脑，只共享选中的文件夹

1. 在同一可信局域网连接两台设备。手机选择一个专用文件夹，点「开启共享」。
2. 在电脑浏览器输入手机显示的完整网址和本次配对码。
3. 拖入文件即可上传，选中文件可下载。等传输完成后，在手机点「停止共享」。

<p align="center"><img width="100%" src="docs/readme/zh/feature.webp" alt="手机与电脑 · 从手机到电脑，只共享选中的文件夹"></p>

## 传完一批照片，再捎上一段文字

用「传输记录」找到刚收到的照片，用「文本中转」把一段文字送到另一台设备。要看今天传了多少，可以打开「流量统计」。

<p align="center"><img width="100%" src="docs/readme/zh/screens.webp" alt="示例界面 · 传完一批照片，再捎上一段文字"></p>

**常用多台设备？** [设备中心 ↗](https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1-device-center.html)

下载设备中心，保存为本地 HTML，添加常用手机的网址。再次共享时打开这个文件即可检查连接。

## 使用说明

下载 HTML 后在电脑浏览器打开，页面使用示例数据。 [使用说明 · 中文](简传-4.0.1-使用说明.md)

<details>
<summary><b>切换语言</b></summary>

新增繁体中文，支持八种语言。手机、浏览器和设备中心可分别在右上角选择语言。网页切换前请先完成传输。

</details>

<details>
<summary><b>只想让对方下载，怎么设置？</b></summary>

先打开只读模式。共享范围包含所选目录和子目录。HTTP 是明文传输，需要加密时请开启 HTTPS 并核对证书指纹。

</details>

<details>
<summary><b>短网址打不开怎么办？</b></summary>

试试手机显示的备用数字网址，再点「电脑连接不上？」检查当前网络。电脑端的「断开」只结束本次连接，要关闭共享请在手机上操作。

</details>

## 构建与源码

<details>
<summary><b>从源码构建</b></summary>

Windows · PowerShell 7 · JDK 17 · Android SDK Platform 35 · Build Tools 35.0.0

- `JAVA_HOME` → JDK 17
- `ANDROID_HOME` → Android SDK
- `lan.nearbox` · Android 8.0+

```powershell
./build.ps1
```

APK → `build/NearBox.apk`

首次构建会生成本地签名材料。请勿提交密钥或密码，签名不同的安装包通常无法覆盖正式版。

**设备中心 · Node.js**

```sh
node device-center.cjs SimplySend-4.0.1-device-center.html
```

历史标签由保存的源码快照补录，提交日期为整理日期。

</details>

[版本与校验值](https://github.com/LeyC/SimplySend/releases/tag/v4.0.1) · [版本记录](HISTORY.md) · [开发与测试](DEVELOPMENT.md) · [归档清单](archives.json)

---

自有代码 © [LeyC](https://github.com/LeyC) · [MIT](LICENSE) · [第三方许可](app/src/main/assets/NOTICE.txt) · [libs](libs/)
