# Pomodoro Focus

A simple Android focus timer written in Java. Tap to start, choose what you're working on
(Uni, Job, Learning…), and the timer counts up until you stop it. Each session is saved
to a calendar so you can see how close you got to your daily targets.

## Features

- **Count-up timer.** Tap the ring or **Start**, pick a category, and the timer counts up.
  It keeps running when the app is closed, and a notification shows the live time with a
  **Stop** button. Sessions shorter than 1 minute are not saved.
- **Categories.** Starts with Uni, Job, Learning and Other. You can add, rename, recolour
  and delete them in **Targets**. Deleting a category keeps its past sessions in the calendar.
- **Daily targets.** One overall daily goal (default 4h), plus an optional target for each
  category. The Timer screen shows today's progress, including the session that is running.
- **Previous day bonus.** Focus beyond the daily goal carries over to the next day, shown as a
  green part of the progress bar, and counts towards that day's goal. Any bonus a day doesn't
  need keeps rolling over.
- **Calendar.** A month view where a filled red circle means the daily goal was reached
  and a red ring means some focus time. Tap a day to see its time per category and every
  session. Long-press a session to delete it.
- Red and black theme. Everything is stored locally on the phone; there's no account and
  no internet access.

## Build and install

The app lives in the `android/` folder. There is no install script; build it from
Android Studio:

1. Open Android Studio, choose **Open**, and select the `android/` folder.
2. Let Gradle sync. It needs Android SDK 37 and JDK 17 or newer (Android Studio ships both).
3. Connect your phone with USB debugging on, or start an emulator, and press **Run**.

To get an APK file instead: **Build > Build App Bundle(s) / APK(s) > Build APK(s)**.
The file is written to `android/app/build/outputs/apk/`.

From the command line (Windows):

```powershell
cd android
.\gradlew.bat assembleDebug
```

Requirements: Android 8.0 (API 26) or newer.

## Project layout

```
android/app/src/main/java/com/arismggr/pomodorofocus/
  MainActivity.java      bottom navigation between the three screens
  data/                  SQLite database (categories, sessions) and settings
  timer/                 count-up timer, its notification and Stop button
  ui/                    Timer, Calendar and Targets screens
  util/                  date and time formatting helpers
```

## Limitations

- Data is stored only on the phone. Uninstalling the app deletes it, unless Android's
  backup restores it.
- A session that runs past midnight is split, so each part counts towards its own day.
  A part shorter than 1 minute is not saved.
- The app remembers the goal of each day from the first time a version with the bonus is opened.
  Earlier days use the goal set at that moment and give no bonus.

## License

[MIT](LICENSE)
