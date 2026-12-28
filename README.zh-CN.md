<div align="center">
  <img src="dayloop/src/main/res/drawable-nodpi/dayloop.png" width="96" alt="Dayloop">
  <h1>Dayloop</h1>
  <p><strong>每天散步，慢慢读完一本书。两种节奏，两个进度环。</strong></p>
  <p>离线安排任务，给每一天留下一段文字、一张照片或一段视频。</p>
  <p><a href="README.md">English</a> · <strong>简体中文</strong></p>
  <p><strong>Android 8+</strong> &nbsp; · &nbsp; Kotlin &nbsp; · &nbsp; Jetpack Compose &nbsp; · &nbsp; Room &nbsp; · &nbsp; <a href="LICENSE">MIT</a></p>
</div>

<table>
<tr><td width="33%" align="center"><strong>今日双环</strong><br><br><a href="docs/images/zh-today.png"><img src="docs/images/zh-today.png" alt="今日双环" width="100%"></a></td><td width="33%" align="center"><strong>展开备注</strong><br><br><a href="docs/images/zh-notes.png"><img src="docs/images/zh-notes.png" alt="展开备注" width="100%"></a></td><td width="33%" align="center"><strong>日历规划</strong><br><br><a href="docs/images/zh-history.png"><img src="docs/images/zh-history.png" alt="日历规划" width="100%"></a></td></tr>
</table>

点卡片打勾，点箭头展开当天的备注与附件。**珊瑚红外环**统计每日重复任务，**紫色内环**统计自定义时间任务。双环只计算所选日期需要执行的任务。卡片上的七个小格显示最近一周的记录，最右边是所选日期。

## 回顾过去，规划未来

在「日历」左右滑动或点箭头翻月，点年月标题可直接选年月。浅色日期属于相邻月份，点它就能跨月。实心底色表示当前选择，珊瑚红描边标出今天。点「回到今天」会在日历中选中今天。

过去日期的小环表示当天所有任务的完成比例。未来日期下方的紫色数字只统计自定义时间任务，提前完成仍计入，没有安排时留空。点日期即可查看当天的双环和清单。

补录过去的单日任务时默认勾选已完成，可以取消。未来任务能提前打卡，勾选记在原执行日。点今天或未来任务旁的铅笔可按日期编辑或移除这次安排。撤销共享完成记录前可核对原生效日和影响范围。

## 给同一天连续添加任务

在「今日」或「日历」点底部导航栏上方的珊瑚红按钮，表单会自动选中按钮上的日期。向下浏览时按钮收起，向上滚动或到达列表底部时重新出现。展开「更多设置」可更换图标、填写任务描述。

[「保存并继续」](docs/images/zh-quick.png)保留分类、执行时间、日期和完成方式。下一项的名称和描述为空，图标恢复为分类默认图标，完成状态按所选日期重新计算。「取消」只丢弃当前未保存的输入。改期保存后仍停留在原日期，点提示中的「查看」可跳到新日期。

## 安排任务时间

打开「管理」，点右上角的「＋」。选择「每日重复」可设置开始日期和可选的结束日期。「自定义时间」支持单日、连续日期和跨月选择的离散日期。连续日期的结束时间可以选「不限」。

| 执行时间 | 示例 | 完成方式 |
| --- | --- | --- |
| 每日重复 | 1 月每天散步 | 每天独立打卡 |
| 单日 | 明天还书 | 只在明天出现 |
| 自定义多日 | 周一、周三、周五读书 | 可选每天独立完成，或所选日期内完成一次 |

选择「所选日期内完成一次」后，周三完成，周五也会显示已完成，周一的状态保持不变。新建时可以勾选「标记为已完成」，多日共享一次完成记录时还可以指定完成生效日。

应用按手机当地时间换日，重新打开时会补齐错过的日期。编辑计划会保留已有历史记录及其备注和附件。如果改期会导致打卡丢失，或隐藏今天的备注和附件，保存时会提示保留相关日期。

## 把清单改成自己的

<table>
<tr><td width="25%" align="center"><strong>计划概览</strong><br><br><a href="docs/images/zh-manage.png"><img src="docs/images/zh-manage.png" alt="计划概览" width="100%"></a></td><td width="25%" align="center"><strong>任务筛选</strong><br><br><a href="docs/images/zh-tasks.png"><img src="docs/images/zh-tasks.png" alt="任务筛选" width="100%"></a></td><td width="25%" align="center"><strong>范围编辑</strong><br><br><a href="docs/images/zh-edit.png"><img src="docs/images/zh-edit.png" alt="范围编辑" width="100%"></a></td><td width="25%" align="center"><strong>颜色与图标</strong><br><br><a href="docs/images/zh-category.png"><img src="docs/images/zh-category.png" alt="颜色与图标" width="100%"></a></td></tr>
</table>

在「管理 → 任务管理」里，按「进行中」「未开始」「已结束」「已归档」查看计划。还可以搜索任务名称，或点「全部时间」筛选每日重复和自定义时间。每个计划只列一次。离散日期之间的空档仍属进行中，提前打卡也不会让计划提前结束。

例如，想从周五起把每日阅读改成 60 分钟，打开任务，把生效日期选为周五，选「当天及之后」并修改名称。只想改周五这一次就选「仅当天」。共享一次完成记录的任务按整项计划编辑。保存前可检查受影响的日期，撤销共享完成记录需要单独确认。

- **移除一次安排**只跳过选定的执行日。**结束计划**保留最后执行日，次日起停止。
- **归档**暂停后续安排，恢复时沿用原日期。已过期的任务可在「已结束」查看历史记录。
- **删除计划**需要确认，仅适用于尚未开始、没有打卡、备注或附件的计划。

首次启动提供 15 个可编辑示例。拖动任务右侧的手柄调整顺序。截图来自 Android 模拟器，使用虚构的打卡记录。点击任意图片查看原图。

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
