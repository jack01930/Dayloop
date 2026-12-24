<div align="center">
  <img src="dayloop/src/main/res/drawable-nodpi/dayloop.png" width="96" alt="Dayloop">
  <h1>Dayloop</h1>
  <p><strong>每天散步，慢慢读完一本书。两种节奏，两个进度环。</strong></p>
  <p>离线记录习惯与阶段目标，给每一天留下一段文字、一张照片或一段视频。</p>
  <p><a href="README.md">English</a> · <strong>简体中文</strong></p>
  <p><strong>Android 8+</strong> &nbsp; · &nbsp; Kotlin &nbsp; · &nbsp; Jetpack Compose &nbsp; · &nbsp; Room &nbsp; · &nbsp; <a href="LICENSE">MIT</a></p>
</div>

<table>
<tr><td width="33%" align="center"><strong>今日双环</strong><br><br><a href="docs/images/zh-today.png"><img src="docs/images/zh-today.png" alt="今日双环" width="100%"></a></td><td width="33%" align="center"><strong>展开备注</strong><br><br><a href="docs/images/zh-notes.png"><img src="docs/images/zh-notes.png" alt="展开备注" width="100%"></a></td><td width="33%" align="center"><strong>按日回看</strong><br><br><a href="docs/images/zh-history.png"><img src="docs/images/zh-history.png" alt="按日回看" width="100%"></a></td></tr>
</table>

点卡片打勾，点箭头展开。**珊瑚红外环**显示今天完成的习惯，**紫色内环**显示阶段目标。连续七个小格从左到右记录最近一周，最右边是所选日期。

## 午夜以后，什么会保留？

| 类型 | 例如 | 第二天 |
| --- | --- | --- |
| 日常习惯 | 晨间散步 | 恢复未完成 |
| 阶段目标 | 读完一本书 | 保留勾选，直到手动修改 |
| 备注和附件 | 今天的读书笔记 | 留在原日期，可从历史查看 |

按手机当地时间换日。即使连续几天没打开，回到应用也会补齐日期。补勾昨天只影响昨天。

## 把清单改成自己的

<table>
<tr><td width="25%" align="center"><strong>计划概览</strong><br><br><a href="docs/images/zh-manage.png"><img src="docs/images/zh-manage.png" alt="计划概览" width="100%"></a></td><td width="25%" align="center"><strong>拖动排序</strong><br><br><a href="docs/images/zh-tasks.png"><img src="docs/images/zh-tasks.png" alt="拖动排序" width="100%"></a></td><td width="25%" align="center"><strong>跨天设置</strong><br><br><a href="docs/images/zh-edit.png"><img src="docs/images/zh-edit.png" alt="跨天设置" width="100%"></a></td><td width="25%" align="center"><strong>颜色与图标</strong><br><br><a href="docs/images/zh-category.png"><img src="docs/images/zh-category.png" alt="颜色与图标" width="100%"></a></td></tr>
</table>

首次启动提供 15 个可编辑示例。拖动任务右侧的手柄调整顺序，归档后可恢复。截图来自 Android 模拟器，使用虚构的打卡记录。点击任意图片查看原图。

界面默认跟随系统语言，中文环境显示简体中文，其他语言环境显示英文。Android 13 及以上可在应用语言设置中选择「系统默认」或指定语言。未改动的示例和分类会随界面切换，自定义标题、备注、打卡记录和附件保持不变。

在「管理」页底部可查看当前安装的版本号。

## 本机数据与隐私

- 无需账号，应用不申请网络权限。任务和备注存放在本机 Room 数据库中。
- 通过系统选择器添加照片和视频。应用保存所选文件的私有副本，移除附件不会删除图库原件。视频会占用额外空间。
- **目前没有同步或导出。卸载或清除应用数据可能导致记录丢失。**

## 从源码运行

需要 JDK 21、Android SDK 36 及 Build Tools 35.0.0。使用 Android Studio 打开根目录并运行 dayloop 模块，或在终端执行以下命令。

~~~sh
git clone https://github.com/jack01930/Dayloop.git
cd Dayloop
./gradlew :dayloop:assembleDebug :dayloop:lintDebug
adb install -r dayloop/build/outputs/apk/debug/dayloop-debug.apk
~~~

Windows 使用 `gradlew.bat`。构建测试包后，在模拟器或测试设备上运行 Room 回归测试。

~~~sh
./gradlew :dayloop:assembleDebugAndroidTest
adb install -r dayloop/build/outputs/apk/androidTest/debug/dayloop-debug-androidTest.apk
adb shell am instrument -w io.github.jack01930.dayloop.dev.test/io.github.jack01930.dayloop.PlanChecks
~~~

## 参与项目

欢迎在 [Issues](https://github.com/jack01930/Dayloop/issues) 提交建议或可复现的问题。请附系统版本、复现步骤和期望结果，截图前遮挡私人内容。提交 PR 前请阅读[贡献说明](CONTRIBUTING.md)。

[MIT](LICENSE) · [jack01930](https://github.com/jack01930)
