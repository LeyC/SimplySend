# 简传 Simply Send

4.0.1 版原生 Android Java 应用，包名 lan.nearbox。手机托管本地 HTTP 服务和静态网页。libs 中包含 JmDNS、SLF4J API、Zip4j、Commons Compress、Commons IO、Commons Codec、Commons Lang 和 XZ for Java。网页端 hash.js 内置 @noble/hashes 1.8.0 的 SHA-256 实现，可离线使用。许可信息见 app/src/main/assets/NOTICE.txt。操作流程见「简传-4.0.1-使用说明.md」。

## 4.0.1 繁体中文

- 手机、文件网页、配对页与独立设备中心可分别切换繁体中文。保留简体中文和其他旧选项的偏好编号。Android 资源位于 values-b+zh+Hant，网页使用 zh-Hant 和对应的安装清单。
- 使用 Node.js 和 Playwright 运行 test/locale401.cjs。CHROME 指向浏览器，CENTER 可指定独立设备中心 HTML，SCREENSHOTS 可指定输出目录。测试拦截网络请求，仅使用模拟文件。
- 运行 node preview.cjs <截图目录> <目标文件.html> 可将预先准备的八种语言示例画面制成离线预览。每种语言需要 on、history、notes、traffic、language 手机图和 pair、tree、computer 电脑图，命名规则见脚本。当前正式版的预览可直接从 Releases 下载，预览素材不是编译 APK 的依赖。

## Windows 构建

准备 JDK 17、Android SDK Platform 35 和 Build Tools 35.0.0。在 PowerShell 7 配置 JAVA_HOME 和 ANDROID_HOME 后运行下列命令。

```powershell
./build.ps1
```

也可通过 -JavaHome、-Tools、-Platform 参数分别传入 JDK 目录、构建工具目录和 android.jar 的绝对路径。脚本通过 aapt2、javac、D8、zipalign 和 apksigner 生成 build/NearBox.apk 并验证签名。无需 Gradle。

首次构建默认在工程父目录的 signing 文件夹生成本地私钥及随机口令文件，可用 -Keys 指定独立的安全目录。请妥善保管这两个文件，勿将其发布。源码压缩包不包含此次签名密钥。自行生成新密钥签名的 APK 不能直接覆盖旧版，更新需沿用相同签名并提高清单中的版本号。

## 语言与图标

- 包名、协议中的 nearbox 标记、密钥别名和本地存储键保留旧值以便原地升级。对外分发时将 build/NearBox.apk 复制为 SimplySend-4.0.1.apk。
- Android 使用 values、values-zh、values-b+zh+Hant、values-fr、values-de、values-es、values-ja 和 values-ko 中的字符串资源。Lang.java 在 Android 13 及以上调用系统应用语言功能，在旧版 Android 通过本机偏好切换。语言菜单保留跟随系统、简体中文和英语的原有编号，再依次追加法语、德语、西班牙语、日语、韩语和繁体中文。未匹配时使用英语资源。
- language.js 管理网页界面语言和服务端提示翻译。language.css 提供宽窄屏样式。浏览器设置与 Android 端互相独立。更新网页后重新生成设备中心。
- brand/celadon.png 保存青瓷绿原图。可运行 java test/PackIcon.java 生成 Android 512 px 和网页 192 px PNG，launcher.xml 提供图标遮罩安全边距，arrows.xml 用于单色图标。

## 主要文件

- Home.java 和 SheetHost.java 显示同位置的共享开关、圆角面板及共享状态，调用系统目录选择器并持久保存选中目录的授权。
- LanService.java 管理前台服务、Wi-Fi 地址、通知、空闲停止和网络变化。
- HistoryProvider.java 仅向用户选择的应用临时授权读取单个文件。文件位置索引单独保存在手机端，清空记录时一并删除。
- PhoneFiles.java 通过 DocumentsContract 访问本地共享目录。
- AllStorage.java 和 DiskFiles.java 处理全部共享存储授权、存储卷和文件读写。LocalName.java 在 Wi-Fi 上通过 mDNS 发布主机名。
- ShareServer.java 实现受限 HTTP 接口、配对、随机条目标识及流式文件读写。FolderScan.java 负责目录统计和占用排行。
- LocalTls.java 通过 JCA 生成每台设备的自签名证书并初始化 TLS。PhoneState.java 负责回收站索引、授权记录、日志和缩略图。QuickTile.java 负责安卓快捷开关。
- TrashIndex.java 负责回收站恢复记录的校验与扫描。tools.js 负责目录身份比对、冲突检查、分阶段备份和回收站恢复界面。
- app/src/main/assets 存放电脑端页面、样式及脚本。

- Archives.java 通过 Zip4j 和 Commons Compress 操作压缩包。TrafficChart.java 绘制速度，PhoneState.java 写入历史流量。SettingsFile.java 仅导入导出指定字段。
- hub.js 提供设备入口、标签页和压缩面板，queue.js 运行并发任务。运行 node device-center.cjs 简传-设备中心.html 生成独立入口。

## 测试

test 下的测试程序独立于 APK。浏览器集成测试需 JDK 17、Node.js 24、playwright-core 和 Chrome，CHROME 环境变量指向浏览器可执行文件。在工程目录下安装测试依赖并运行下列命令。

```powershell
npm install --no-save playwright-core
New-Item -ItemType Directory -Force test-run
Set-Location test-run
node ../device-center.cjs 简传-设备中心.html
javac -encoding UTF-8 -cp "../libs/*" -d . ../app/src/main/java/lan/nearbox/Archives.java ../app/src/main/java/lan/nearbox/TrashIndex.java ../test/ArchiveSamples.java ../app/src/main/java/lan/nearbox/ShareServer.java ../app/src/main/java/lan/nearbox/DiskFiles.java ../app/src/main/java/lan/nearbox/LocalTls.java ../app/src/main/java/lan/nearbox/FolderScan.java ../test/Fixture.java
node ../test/smoke.cjs
node ../test/smoke.cjs --disk
node ../test/v2.cjs
node ../test/v21.cjs
node ../test/v22.cjs
node ../test/v30.cjs
node ../test/v31.cjs
node ../test/v35.cjs
node ../test/v34.cjs
node ../test/startup.cjs
node ../test/v311.cjs
javac -encoding UTF-8 -cp ".;../libs/*" -d . ../test/RecoveryTest.java
java -cp ".;../libs/*" lan.nearbox.RecoveryTest
node ../test/center.cjs
javac -cp "../libs/*" -d . ../test/NameTest.java
java -cp ".;../libs/*" NameTest
```

测试在回环地址运行，临时目录和截图存于 test-run。预期含一次错误配对返回的 403。AndroidTest.java、PanelTest.java、ScopeTest.java、ConnectionCheckTest.java 和 LanguageTest.java 用于 JUnit 4.13.2 和 Robolectric 4.14.1，需提供 SDK 35、已编译应用类和指向打包后资源的 com/android/tools/test_config.properties。PhonePreview.java 另需 nativeruntime-dist-compat 1.0.16 用于 Android 控件绘制。测试框架和编译工具均未打包。


JDK 17 下运行文件描述符测试时，为测试用 JVM 添加 --add-opens=java.base/java.io=ALL-UNNAMED。PanelTest.java 还需要与 PhonePreview.java 相同的原生绘制依赖。运行 test/startup.cjs 时将 PREVIEW 设为 1，生成 center400 的三种预览。运行 test/v34.cjs 生成 files400、tree400 和 facts400 的预览。运行 test/v35.cjs 生成七种语言的记录面板及其他网页预览。将这些图片放在 Android 截图目录的同级 tests 目录中，在 Android 截图目录运行 node ../NearBox/test/preview400.cjs 简传-4.0.0-双端界面预览.html 即可导出离线预览。
    
## 共享准备和联动

LanService 在展示数字地址前调用 ShareServer.checkHome 读取完整首页，HTTPS 自检使用本设备证书。LocalName 等待本项目 JmDNS 实现进入已发布状态，超过 9 秒优先显示数字地址，并保留后续恢复。进度随阶段更新，手机自检独立于电脑版回执。

用户打开设备中心后，hub.js 仅对已列出的地址发起 /presence 检测。地址身份一致时，设备中心把服务端的一次性随机值发回 /presence/confirm。回执与本次共享、请求地址、浏览器来源及来源 IP 对应，不能用于文件访问。设备中心页面隐藏或关闭时暂停检测。静态脚本、样式、图标使用内容标识缓存，其他响应默认 no-store。

## 电脑连接排查

ConnectionCheck 仅在用户发起检测时读取 Android 的 Wi-Fi 地址、路由相关配置、VPN 和代理信息、文件授权及当前共享状态。ShareServer.homeResponds 复用启动时的本机 HTTP 或 HTTPS 检查。错误主机名、跨子网及连接数超限的提示仅使用本次服务内最近 45 秒的事件时间戳。配对重试提示使用原有冷却时间。未增加 Android 权限。

ConnectionHelp 在同一张面板上显示自动结果与条件选项，支持返回、重新检测及复制本轮数字网址。设备中心回执只证明有设备中心近期可达，手机无法读取电脑代理设置或推断路由器是否隔离终端。问答不会写入持久化存储。中英文文案放在 values-zh/help.xml 和 values/help.xml，fix_ 开头的字符串用换行分隔标题和建议。

## 3.4.0 界面

RefreshScroll.java 在首页顶部识别下拉手势，只调用 Home 刷新显示。网页主题逻辑由 language.js 提供，文件页和独立设备中心使用同一份按钮定义。文件管理器保留单窗口标签页，沿用原主窗口的标签存储键。hub.js 按需加载左侧目录树，不在配对时递归读取文件。plus.js 在文件夹属性面板中调用 /analysis 统计大小，关闭或停止统计时按任务标识请求取消。普通文件保留按需 SHA-256 计算。

## 3.4.1 APK 安装

HistoryProvider 显式识别 .apk 和 .APK。Home 仅在本机用户点按传输记录后检查 canRequestPackageInstalls，必要时引导至简传的安装来源设置。返回时重新验证已索引的文件和实际授权，再用带单一 content URI 和临时只读授权的 ACTION_VIEW 交给系统。安装由用户在系统界面确认。其他文件继续通过打开方式选择器处理。网页不提供安装操作。

## 3.5.0 语言与深色共享

手机深色模式使用低亮度的共享卡片与开启、停止按钮。文件管理器的收藏分组与管理按钮统一命名。Android 资源随包分发，language.js 提供网页和离线设备中心共用的静态词表。界面使用本地化文本，日志按操作动词翻译，保留文件名和用户输入。新语言的部分帮助文案经离线机器翻译辅助，未做全量母语审校。

在 Android 15 的 Robolectric 测试中，PanelTest 对七种语言运行共享页、设置、网络诊断和安装授权场景。v35.cjs 通过本机回环服务器对七个地区执行配对、文件夹属性、上传校验、下载内容比较、语言切换和跨宽度排版测试。测试使用临时文件及示例地址。

## 4.0.0 共享范围与系统提示

- ShareServer 按存储实现和根标识创建 scope。/history 使用服务端的范围读取或清空。PhoneState 在同一把锁下更新 100 条共享历史与 HistoryProvider 的逐条索引。旧版无归属记录和不匹配的索引仅供本机查看。没有可打开文件的操作也带有范围，且没有文件授权。网页清空只作用于当前范围，手机端清空全部需要确认。
- ScopeTest.java 验证旧记录、重复记录、索引损坏、截断对齐、服务端范围和只读限制。PanelTest.java 还检查清空后文件授权与提示入口。v35.cjs 使用七种语言验证网页清空与取消。
- Home 在通知不可见时提示从首页停止共享，点按可进入系统设置。Android 8 至 10 首次通过系统选择共享文件夹前会展示一次目录引导。新增的七种语言资源见各 values 目录的 release.xml。
