<div align="center">
  <img src="dayloop/src/main/res/drawable-nodpi/dayloop.png" width="96" alt="Dayloop">
  <h1>Dayloop</h1>
  <p><strong>A daily walk. A book to finish. Two rings for two different rhythms.</strong></p>
  <p>Plan tasks offline, with notes, photos and video for each day.</p>
  <p><strong>English</strong> · <a href="README.zh-CN.md">简体中文</a></p>
  <p><strong>Android 8+</strong> &nbsp; · &nbsp; Kotlin &nbsp; · &nbsp; Jetpack Compose &nbsp; · &nbsp; Room &nbsp; · &nbsp; <a href="LICENSE">MIT</a></p>
</div>

<table>
<tr><td width="33%" align="center"><strong>Today</strong><br><br><a href="docs/images/en-today.png"><img src="docs/images/en-today.png" alt="Today" width="100%"></a></td><td width="33%" align="center"><strong>Notes & media</strong><br><br><a href="docs/images/en-notes.png"><img src="docs/images/en-notes.png" alt="Notes & media" width="100%"></a></td><td width="33%" align="center"><strong>Calendar</strong><br><br><a href="docs/images/en-history.png"><img src="docs/images/en-history.png" alt="Calendar" width="100%"></a></td></tr>
</table>

Tap a card to check off a task. Tap its arrow to add notes, photos or video for that date. The **coral outer ring** counts everyday tasks and the **violet inner ring** counts tasks with custom dates. Only tasks scheduled for the selected day count. The seven squares on each card show the week ending on that date.

## Review past days and plan ahead

In **Calendar**, swipe or use the arrows to change months. Tap the month heading to jump to a year and month, or tap a faded date to open the adjacent month. A filled circle shows the selection. A coral outline marks today. **Back to today** selects today without leaving the calendar.

On past days, a small ring shows the proportion of all scheduled tasks completed. Purple numbers under future dates count tasks with custom dates, including those finished early. Zero counts stay blank. Select a day to see its two rings and checklist.

A past single-day task starts checked unless you clear the checkbox. Ticking a future task records completion on its scheduled day. Tap the pencil for today or a future date to edit the plan or skip one occurrence. Before undoing a shared completion, review its effective date and all affected dates.

## Add several tasks for the same date

In **Today** or **Calendar**, tap the coral button above the navigation bar. The form starts on the date shown on the button. If the button is hidden, scroll up or reach the end of the list. Choose **More settings** to change the icon or add a description.

[Save and continue](docs/images/en-quick.png) keeps the category, schedule and completion rule. The next task starts with a blank name and description, the category icon and a fresh completion state. **Cancel** discards only the current draft. If you change the date, the original day stays selected after saving. Tap **View** to jump to the new date.

## Plan a task

Open **Manage → +**. Choose **Every day** to set a start date and an optional end date. For **Custom dates**, choose one day, a range or specific dates across months. A range can have **No end date**.

| Schedule | Example | How to check it off |
| --- | --- | --- |
| Every day | Take a morning walk in January | Check off each day separately. |
| One day | Return a book tomorrow | It appears only tomorrow. |
| Multiple dates | Read on Monday, Wednesday and Friday | Check off each date, or finish once for the whole plan. |

With **Complete once for all dates**, finishing on Wednesday also checks off Friday. Monday stays unchanged. When adding a task you have already finished, select **Already completed** and choose the effective date for a shared completion.

Dayloop uses local time and fills in missed days when you return. Editing a plan keeps previous entries and their notes and media. If a change would discard a check-in or hide today's notes or attachments, Dayloop asks you to keep those dates.

## Make the list yours

<table>
<tr><td width="25%" align="center"><strong>Overview</strong><br><br><a href="docs/images/en-manage.png"><img src="docs/images/en-manage.png" alt="Overview" width="100%"></a></td><td width="25%" align="center"><strong>Task filters</strong><br><br><a href="docs/images/en-tasks.png"><img src="docs/images/en-tasks.png" alt="Task filters" width="100%"></a></td><td width="25%" align="center"><strong>Edit scope</strong><br><br><a href="docs/images/en-edit.png"><img src="docs/images/en-edit.png" alt="Edit scope" width="100%"></a></td><td width="25%" align="center"><strong>Colors & icons</strong><br><br><a href="docs/images/en-category.png"><img src="docs/images/en-category.png" alt="Colors & icons" width="100%"></a></td></tr>
</table>

Under **Manage → Tasks**, choose **Active**, **Upcoming**, **Ended** or **Archive**. Search by name or use **All schedules** to filter by schedule type. Each plan appears once. Gaps between selected dates count as active, and checking off a future task does not end the plan early.

To increase daily reading to 60 minutes starting Friday, open the task, pick Friday as the effective date, choose **This day onward** and edit the name. Choose **Only this day** to change Friday alone. Tasks with a shared completion are edited as a whole. Review affected dates before saving. Undoing a shared completion requires separate confirmation.

- **Remove an occurrence** to skip one date. **End plan** keeps the last scheduled day and stops later occurrences.
- **Archive** pauses the schedule. Restoring brings back its original dates. Look under **Ended** for records of expired plans.
- **Delete plan** requires confirmation and is available only before the plan starts if there are no check-ins, notes or attachments.

Start with 15 editable examples. Drag a handle to reorder tasks. These emulator screenshots use sample check-ins. Open any image for a closer look.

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
