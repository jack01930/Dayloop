<div align="center">
  <img src="dayloop/src/main/res/drawable-nodpi/dayloop.png" width="96" alt="Dayloop">
  <h1>Dayloop</h1>
  <p><strong>A daily walk. A book to finish. Two rings for two different rhythms.</strong></p>
  <p>Track habits and longer goals offline, with notes, photos and video for each day.</p>
  <p><strong>English</strong> · <a href="README.zh-CN.md">简体中文</a></p>
  <p><strong>Android 8+</strong> &nbsp; · &nbsp; Kotlin &nbsp; · &nbsp; Jetpack Compose &nbsp; · &nbsp; Room &nbsp; · &nbsp; <a href="LICENSE">MIT</a></p>
</div>

<table>
<tr><td width="33%" align="center"><strong>Today</strong><br><br><a href="docs/images/en-today.png"><img src="docs/images/en-today.png" alt="Today" width="100%"></a></td><td width="33%" align="center"><strong>Notes & media</strong><br><br><a href="docs/images/en-notes.png"><img src="docs/images/en-notes.png" alt="Notes & media" width="100%"></a></td><td width="33%" align="center"><strong>History</strong><br><br><a href="docs/images/en-history.png"><img src="docs/images/en-history.png" alt="History" width="100%"></a></td></tr>
</table>

Tap a card to check in or its arrow to open a note. The **coral outer ring** counts daily habits. The **violet inner ring** tracks longer goals. The seven squares on each card end on the selected date.

## What happens at midnight?

| Type | Example | Next day |
| --- | --- | --- |
| Habit | Morning walk | Starts unchecked |
| Goal | Finish a book | Stays checked until you change it |
| Notes & media | A page of reading notes | Stay with the original date |

Dayloop uses local time and fills in missed dates when you return. Checking off yesterday’s walk changes only yesterday.

## Make the list yours

<table>
<tr><td width="25%" align="center"><strong>Overview</strong><br><br><a href="docs/images/en-manage.png"><img src="docs/images/en-manage.png" alt="Overview" width="100%"></a></td><td width="25%" align="center"><strong>Reorder</strong><br><br><a href="docs/images/en-tasks.png"><img src="docs/images/en-tasks.png" alt="Reorder" width="100%"></a></td><td width="25%" align="center"><strong>Reset rules</strong><br><br><a href="docs/images/en-edit.png"><img src="docs/images/en-edit.png" alt="Reset rules" width="100%"></a></td><td width="25%" align="center"><strong>Colors & icons</strong><br><br><a href="docs/images/en-category.png"><img src="docs/images/en-category.png" alt="Colors & icons" width="100%"></a></td></tr>
</table>

Start with 15 editable examples. Drag a handle to reorder tasks, archive old ones and restore them later. These emulator screenshots use sample check-ins. Open any image for a closer look.

Dayloop follows your system language. Chinese displays in Simplified Chinese, with English as the fallback. On Android 13+, choose **System default** in the app language settings to follow the phone, or select a specific language. Built-in labels and unedited examples switch with the interface. Your custom titles, notes, check-ins and attachments stay intact.

Find the installed version at the bottom of **Manage**.

## Your data

- No account or internet permission. Tasks and notes live in a local Room database.
- Use the system picker to attach photos and videos. Dayloop stores private copies. Removing a copy leaves the original intact. Large videos use extra device storage.
- **There is no sync or export. Uninstalling or clearing app data may erase your records.**

## Build from source

Use JDK 21, Android SDK 36 and Build Tools 35.0.0. Open the repository in Android Studio and run the dayloop module, or use the wrapper.

~~~sh
git clone https://github.com/jack01930/Dayloop.git
cd Dayloop
./gradlew :dayloop:assembleDebug :dayloop:lintDebug
adb install -r dayloop/build/outputs/apk/debug/dayloop-debug.apk
~~~

On Windows use `gradlew.bat`. Run the Room regression checks on an emulator or test device after installing the debug build.

~~~sh
./gradlew :dayloop:assembleDebugAndroidTest
adb install -r dayloop/build/outputs/apk/androidTest/debug/dayloop-debug-androidTest.apk
adb shell am instrument -w io.github.jack01930.dayloop.dev.test/io.github.jack01930.dayloop.PlanChecks
~~~

## Contribute

[Open an issue](https://github.com/jack01930/Dayloop/issues) with your Android version, steps to reproduce and expected result. Redact private content from screenshots. See [Contributing](CONTRIBUTING.md) before submitting a pull request.

[MIT](LICENSE) · [jack01930](https://github.com/jack01930)
