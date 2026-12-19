# 简传 · SimplySend

[下载 Android 安装包](https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0.apk) · [下载电脑预览](https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0-preview.html) · [电脑设备中心](https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0-device-center.html) · [版本说明与校验值](https://github.com/LeyC/SimplySend/releases/tag/v4.0.0)

通过局域网在 Android 和电脑浏览器之间传送文件。可以选择一个文件夹共享，也可以只允许对方查看和下载。电脑端无需安装客户端。

## 第一次传文件

1. 在可信网络中让两端连上同一局域网。首次试用可选择一个空文件夹。
2. 手机端开启共享，在电脑浏览器输入手机显示的网址和配对码。
3. 把文件拖入网页，等传输完成后在手机端停止共享。

原名近传，依旧使用原包名。详见[操作说明](简传-4.0.0-使用说明.md)，包括共享范围、设备管理与连接排查。

## 从源码构建

当前源码 **v4.0.0** · Android 8.0 起 · 包名 `lan.nearbox`

在 Windows 上安装 PowerShell 7、JDK 17、Android SDK Platform 35 和 Build Tools 35.0.0。设置 `JAVA_HOME` 与 `ANDROID_HOME` 后，在仓库根目录运行下列命令。

```powershell
./build.ps1
```

生成的安装包位于 `build/NearBox.apk`。首次构建会在本机生成签名材料。自行构建的安装包通常不能直接覆盖另一签名的正式版，建议在独立测试机验证。不要提交签名密钥或密码。

如需独立设备中心页面，可在安装 Node.js 后运行 `node device-center.cjs SimplySend.html`。

## 版本与开发资料

[版本记录](HISTORY.md) · [原版说明与测试方法](DEVELOPMENT.md) · [归档校验清单](archives.json)

本仓库依据保存的源码包逐版补录。每个标签对应一份真实源码快照，提交时间为整理时间。历史标签用于查看源码。当前提供 4.0.0 的正式签名安装包和电脑预览。

## 许可

自有代码采用 [MIT 许可证](LICENSE)，版权归 LeyC 所有。

第三方组件遵循各自的许可条款。详见 [NOTICE](app/src/main/assets/NOTICE.txt) 和 [libs](libs/)，包括 JmDNS、SLF4J、Zip4j、Apache Commons、XZ for Java 和 @noble/hashes。
