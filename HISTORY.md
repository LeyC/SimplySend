# 简传版本记录

共 17 个版本，按 Android 版本代码排列。4.0.0 及以前的标签由存档源码补录，提交时间反映整理日期。4.0.1 起提供正式发布提交及单独的构建源码包。

| 标签 | 版本代码 | 本版要点 | 原源码包 |
| --- | ---: | --- | --- |
| v4.0.0 | 16 | 按共享范围隔离记录，完善权限提示和旧版系统选目录引导 | `SimplySend-4.0.0-source.zip` |
| v4.0.1 | 17 | 手机、配对页、文件管理和设备中心新增繁体中文 | [SimplySend-4.0.1-source.zip](https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1-source.zip) |
| v3.5.0 | 15 | 七种界面语言与夜间显示 | `SimplySend-3.5.0-source.zip` |
| v3.4.1 | 14 | 从手机传输记录安装 APK | `SimplySend-3.4.1-source.zip` |
| v3.4.0 | 13 | 手机下拉刷新与网页操作调整 | `SimplySend-3.4.0-source.zip` |
| v3.3.0 | 12 | 补充电脑连接故障排查 | `SimplySend-3.3.0-source.zip` |
| v3.2.0 | 11 | 开启共享时增加双端确认 | `SimplySend-3.2.0-source.zip` |
| v3.1.3 | 10 | 从手机打开传输记录中的文件 | `SimplySend-3.1.3-source.zip` |
| v3.1.2 | 9 | 调整首页和应用内面板 | `SimplySend-3.1.2-source.zip` |
| v3.1.1 | 8 | 双向同步防误覆盖 | `SimplySend-3.1.1-source.zip` |
| v3.1.0 | 7 | 近传更名为简传，更新图标与语言选项 | `SimplySend-3.1.0-source.zip` |
| v3.0.0 | 6 | 电脑端设备管理与连接诊断 | `NearBox-3.0.0-source.zip` |
| v2.2.0 | 5 | 双窗口整理文件 | `NearBox-2.2.0-source.zip` |
| v2.1.0 | 4 | 管理常用文件夹的快捷入口 | `NearBox-2.1.0-source.zip` |
| v2.0.0 | 3 | 电脑端文件管理、增量备份与双向同步 | `NearBox-2.0.0-source.zip` |
| v1.1.0 | 2 | 简化再次连接时的网址输入 | `NearBox-1.1.0-source.zip` |
| v1.0.0 | 1 | 近传初版，在局域网浏览器内传送文件 | `NearBox-source.zip` |

在仓库内使用 `git tag --sort=-v:refname` 查看标签。例如，运行 `git diff --stat v1.0.0 v2.0.0` 对比两个版本。运行 `git archive -o ../source-v1.0.0.zip v1.0.0` 可导出指定版本，不会切换当前工作目录。

[归档校验清单](archives.json) 中的 SHA-256 对应原始源码压缩包和原版 APK。重新打包或使用新密钥构建后，文件摘要会不同。
