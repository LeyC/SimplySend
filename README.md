# 近传 NearBox

原生 Android Java 应用，包名 lan.nearbox。手机托管本地 HTTP 服务和静态网页。无外部运行时依赖。操作流程见「使用说明.md」。

## Windows 构建

准备 JDK 17、Android SDK Platform 35 和 Build Tools 35.0.0。在 PowerShell 7 配置 JAVA_HOME 和 ANDROID_HOME 后运行：

```powershell
./build.ps1
```

也可通过 -JavaHome、-Tools、-Platform 参数分别传入 JDK 目录、构建工具目录和 android.jar 的绝对路径。脚本通过 aapt2、javac、D8、zipalign 和 apksigner 生成 build/NearBox.apk 并验证签名。无需 Gradle。

首次构建默认在工程父目录的 signing 文件夹生成本地私钥及随机口令文件，可用 -Keys 指定独立的安全目录。请妥善保管这两个文件，勿将其发布。源码压缩包不包含此次签名密钥。自行生成新密钥签名的 APK 不能直接覆盖旧版，更新需沿用相同签名并提高清单中的版本号。

## 主要文件

- Home.java 显示共享状态，调用系统目录选择器并持久保存选中目录的授权。
- LanService.java 管理前台服务、Wi-Fi 地址、通知、空闲停止和网络变化。
- PhoneFiles.java 通过 DocumentsContract 访问本地共享目录。
- ShareServer.java 实现受限 HTTP 接口、配对、随机条目标识及流式文件读写。
- app/src/main/assets 存放电脑端页面、样式及脚本。

## 测试

test 下的测试程序独立于 APK。浏览器集成测试需 JDK 17、Node.js 24、playwright-core 和 Chrome，CHROME 环境变量指向浏览器可执行文件。在工程目录下安装测试依赖并执行：

```powershell
npm install --no-save playwright-core
New-Item -ItemType Directory -Force test-run
Set-Location test-run
javac -encoding UTF-8 -d . ../app/src/main/java/lan/nearbox/ShareServer.java ../test/Fixture.java
node ../test/smoke.cjs
```

测试在回环地址运行，临时目录和截图存于 test-run。预期含一次错误配对返回的 403。AndroidTest.java 用于 JUnit 4.13.2 和 Robolectric 4.14.1，需提供 SDK 35、已编译应用类和指向打包后资源的 com/android/tools/test_config.properties。测试框架和编译工具均未打包。
