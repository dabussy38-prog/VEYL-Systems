# Cadence — Offline-First Android Routine & Productivity App

**Cadence** is a native Kotlin + Jetpack Compose + Material 3 routine planner, task manager, smart scheduler, sleep tracker, and real Android alarm clock designed to work 100% offline with zero accounts, subscriptions, or cloud dependencies.

---

## Architecture & Tech Stack

- **UI:** Jetpack Compose + Material Design 3 (Dark-first Obsidian & Charcoal theme with Purple & Blue accents, plus Light & System themes), adaptive `NavigationBar` / `NavigationRail`, edge-to-edge insets, bundled `Plus Jakarta Sans` & `JetBrains Mono` typography.
- **Architecture:** Clean MVVM (`MainViewModel` + `StateFlow`), Repository pattern (`RoutineRepository`, `TaskRepository`, `BackupRepository`), pure domain scheduling engines (`RecurrenceEngine`, `SmartScheduler`, `StatsCalculator`, `DateTimeUtils`).
- **Persistence:** Room SQLite (`CadenceDatabase` with `routine_activities`, `completion_records`, `tasks`, `subtasks`, and `categories`) + Jetpack DataStore (`CadencePreferences`).
- **Alarms & Notifications:** Native `AlarmManager` (`setAlarmClock` / `setExactAndAllowWhileIdle` with graceful fallback), `AlarmRingingService` (`mediaPlayback` foreground service), `AlarmRingingActivity` (full-screen lock-screen Snooze/Dismiss UI), `AlarmReceiver`, and `BootAndTimeReceiver` for reboot, time-zone, and system-time recovery.

---

## Implemented Features

1. **Onboarding (First Launch):** Theme selection (Dark / Light / System), preferred bedtime & wake-up setup, clear Android notification & exact-alarm permission explanations, optional first activity creation, and Skip option (no pre-populated personal schedule).
2. **Home Dashboard:** Today's date/day, next upcoming activity card with live countdown timer, daily progress ring & goal tracking, remaining/completed tasks summary, sleep window pill, today's timeline, and Quick Add button.
3. **Routine Planner:** Daily, Weekly, and Monthly calendar views; create, edit, duplicate, complete, and delete activities; one-time and custom recurrence patterns (Daily, Weekdays, Weekends, Weekly day-picker, Every N Days, Monthly); categories, colors, descriptions, and notes.
4. **Smart Scheduling:** Fixed (locked) vs. Flexible activities, real-time overlap/conflict detection, protection so Fixed activities are never moved silently, free time-slot suggestions, and optional one-tap adjustment of conflicting Flexible activities.
5. **Real Alarms & Reminders:** Exact `AlarmManager` alarms that ring when the app is closed, custom alarm sound picker, vibration toggle, snooze & dismiss from both lock-screen UI and notification actions, pre-activity reminders, reboot recovery (`BOOT_COMPLETED`), and time-zone / system-time change rescheduling.
6. **Task & Homework Manager:** Deadlines (date + time), priorities (`Low`, `Medium`, `High`, `Urgent`), subtasks with completion progress, overdue badges, category organization, and optional deadline reminders.
7. **Goals, Statistics & Sleep:** Daily & weekly goals, completion percentages, consistency streak, weekly bar chart, category breakdown, activity history, plus Sleep Management with planned sleep duration, bedtime wind-down reminders, and wake-up alarms.
8. **Settings & Backup:** Theme & 24-hour clock toggles, permission status & defaults, JSON export/import via Android Storage Access Framework, one-tap local snapshot backup/restore, and data reset with confirmation.

---

## Running on Windows (Android Studio Emulator)

1. **Install Prerequisites on Windows:**
   - Download and install **Android Studio** (Meerkat / Ladybug or newer).
   - During setup (or via **Settings → Languages & Frameworks → Android SDK**), install:
     - **Android SDK Platform** (API 36 / 37)
     - **Android SDK Build-Tools**
     - **Android Emulator** & **Android SDK Platform-Tools**
2. **Open the Project:**
   - Extract or clone this project folder on Windows.
   - Open **Android Studio → Open** and select the root project folder (`Cadence`).
   - Wait for **Gradle Sync** to finish automatically.
3. **Create an Emulator:**
   - Open **Device Manager** (right sidebar) → **Create Virtual Device** (e.g., Pixel 8, API 34–36 image).
4. **Run the App:**
   - Select the `app` run configuration and your Emulator, then click **Run (Shift+F10)**.
5. **Run Unit & Robolectric Tests on Windows:**
   ```powershell
   .\gradlew.bat :app:testDebugUnitTest
   ```
6. **Build Debug APK on Windows:**
   ```powershell
   .\gradlew.bat :app:assembleDebug
   ```
   Output APK: `app\build\outputs\apk\debug\app-debug.apk`

---

## Installing on a Real Android Phone

### Option A: Direct USB Install via Android Studio / ADB
1. On your Android phone, go to **Settings → About phone** and tap **Build number** 7 times to enable **Developer options**.
2. Open **Settings → System → Developer options** and enable **USB debugging**.
3. Connect the phone to your Windows PC via USB and accept the **Allow USB debugging** prompt on your phone.
4. Click **Run** in Android Studio, or install the built APK via PowerShell:
   ```powershell
   adb install -r app\build\outputs\apk\debug\app-debug.apk
   ```

### Option B: Copy APK File to Phone
1. Build `app-debug.apk` (or generate a signed Release APK via **Build → Generate Signed Bundle / APK...** in Android Studio).
2. Transfer the `.apk` file to your phone and tap it in your phone's Files app to install (allow *Install unknown apps* if prompted).

### Ensuring Reliable Alarms on Physical Phones
- Grant **Notifications** and **Alarms & reminders (Exact alarms)** when prompted in Onboarding or Settings.
- On devices with aggressive battery savers (e.g., Xiaomi, Samsung, OnePlus), set Cadence's battery usage to **Unrestricted** in Android **App Info → Battery**.
