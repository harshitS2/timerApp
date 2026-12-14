# TimerApp (Android)

A fully local Android timer, stopwatch, and checklist app built with **Kotlin**, **Jetpack Compose**, **Room Database**, and **WorkManager**. Runs completely offline with background support via exact alarms and foreground service.

## Features

### Timers ⏱️
- Create countdown timers with custom durations (days, hours, minutes, seconds)
- Quick preset durations
- Count-up timer mode (stopwatch-style)
- Repeat timers automatically
- Visual progress indicator
- **Background persistence** - timers continue running even when app is closed/swiped away
- Exact alarms for precise notifications
- Warning notifications at 1 hour and 5 minutes remaining
- Snooze functionality (5 minutes)

### Stopwatches ⏱️
- Multiple stopwatches with lap timing
- High precision (millisecond updates)
- Lap history with split times and total times
- Background persistence with foreground service

### Checklist ✅
- Create checklist items with due dates and times
- Priority levels (Low, Normal, High, Urgent) with color coding
- Custom reminders (15 min, 30 min, 1 hr, 3 hr, 6 hr, 12 hr, 1 day, 2 days, 1 week before due)
- Smart urgency indicators:
  - 🔴 **Critical**: 1 hour left (high priority notification)
  - 🟠 **Warning**: 1 day left
  - 🔵 **Soon**: Within a week
  - ⚫ **Overdue**: Past due date
- Drag to reorder (coming soon)
- Categories for organization
- Swipe actions for quick edit/delete
- Filter by All, Pending, Completed, Overdue, Upcoming
- Search functionality

### Background Operation 🔄
- **Foreground Service** keeps timers running in background
- **Exact Alarms** (setExactAndAllowWhileIdle) for precise notifications even in Doze mode
- **Boot Receiver** reschedules all alarms on device reboot
- **Auto-resume** timers/stopwatches on app launch with elapsed time calculation
- Works on Android 8.0+ (API 26+), optimized for Android 14+

### Data Persistence 💾
- **Room Database** (SQLite) for local storage
- No cloud sync, no accounts, completely offline
- Automatic migrations support
- Data survives app updates and device reboots

## Requirements

- **Android 8.0+** (API 26+)
- **Android Studio** (Koala 2024.1.1 or later recommended)
- **JDK 17+**
- **Gradle 8.4+** (included via wrapper)

## Building the App

### Option 1: Android Studio (Recommended)

1. **Open Android Studio**
2. **File → Open** → Select `D:\TImerApp\TimerApp-Android` folder
3. Wait for Gradle sync to complete
4. Connect your Android device via USB (enable USB debugging) or create an emulator
5. Click **▶️ Run** (Shift+F10)

### Option 2: Command Line

```cmd
# Navigate to project
cd D:\TImerApp\TimerApp-Android

# Build debug APK
gradlew.bat assembleDebug

# Install to connected device
gradlew.bat installDebug

# Build release APK (requires signing config)
gradlew.bat assembleRelease
```

### Option 3: Generate Signed APK for Distribution

1. In Android Studio: **Build → Generate Signed Bundle/APK**
2. Choose **APK**
3. Create new keystore or use existing
4. Select **release** build type
5. Finish → Find APK in `app/release/`

## Project Structure

```
TimerApp-Android/
├── app/
│   ├── src/main/
│   │   ├── java/com/example/timerapp/
│   │   │   ├── data/           # Room entities, DAOs, Database, Repository
│   │   │   │   ├── TimerEntity.kt
│   │   │   │   ├── StopwatchEntity.kt
│   │   │   │   ├── ChecklistItem.kt
│   │   │   │   ├── TimerDao.kt
│   │   │   │   ├── StopwatchDao.kt
│   │   │   │   ├── ChecklistDao.kt
│   │   │   │   ├── AppDatabase.kt
│   │   │   │   ├── Repository.kt
│   │   │   │   └── converters/
│   │   │   ├── notification/   # Notification system
│   │   │   │   ├── NotificationManager.kt
│   │   │   │   ├── NotificationActionReceiver.kt
│   │   │   │   └── BootReceiver.kt
│   │   │   ├── timer/          # Timer logic
│   │   │   │   ├── TimerViewModel.kt
│   │   │   │   ├── TimerForegroundService.kt
│   │   │   │   └── TimerScreenContent.kt
│   │   │   ├── stopwatch/      # Stopwatch logic
│   │   │   │   ├── StopwatchViewModel.kt
│   │   │   │   └── StopwatchScreenContent.kt
│   │   │   ├── checklist/      # Checklist logic
│   │   │   │   ├── ChecklistViewModel.kt
│   │   │   │   └── ChecklistScreenContent.kt
│   │   │   ├── ui/             # UI components
│   │   │   │   ├── MainActivity.kt
│   │   │   │   ├── theme/
│   │   │   │   └── settings/
│   │   │   └── TimerApplication.kt
│   │   ├── res/
│   │   │   ├── values/strings.xml, colors.xml, themes.xml
│   │   │   ├── xml/backup_rules.xml, data_extraction_rules.xml
│   │   │   └── drawable/ (icons needed)
│   │   └── AndroidManifest.xml
│   ├── build.gradle.kts
│   └── proguard-rules.pro
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradlew / gradlew.bat
└── gradle/wrapper/gradle-wrapper.properties
```

## Key Implementation Details

### Timer Persistence
- Uses **Foreground Service** (`TimerForegroundService`) with `FOREGROUND_SERVICE_TYPE_DATA_SYNC`
- Updates every second via `Handler` on main thread
- Calculates elapsed time from `lastStartedAt` on app resume
- Handles repeats by recreating timer with full duration
- Schedules exact alarms for completion/warning notifications

### Checklist Reminders
- **Exact Alarms** via `AlarmManager.setExactAndAllowWhileIdle()`
- Four notification types per item: Critical (1hr), Warning (1day), Custom offset, Due time
- Requires `SCHEDULE_EXACT_ALARM` and `USE_EXACT_ALARM` permissions (Android 12+)
- Automatically rescheduled on boot via `BootReceiver`

### Notification Channels
| Channel | Importance | Use Case |
|---------|------------|----------|
| `timer_channel` | HIGH | Timer completion (full-screen intent) |
| `timer_warning_channel` | DEFAULT | 1hr/5min warnings |
| `checklist_channel` | DEFAULT | Normal reminders |
| `checklist_critical_channel` | HIGH | 1hr critical alerts |

### Background Execution Limits (Android 8+)
- Foreground service keeps process alive
- `START_STICKY` restarts service if killed
- Exact alarms work in Doze mode with `setExactAndAllowWhileIdle()`
- Battery optimization: Add app to "Unrestricted" in battery settings for best reliability

## Permissions Required

```xml
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_DATA_SYNC" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
<uses-permission android:name="android.permission.WAKE_LOCK" />
<uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" />
<uses-permission android:name="android.permission.USE_EXACT_ALARM" />
<uses-permission android:name="android.permission.VIBRATE" />
```

## Customization

### Adding Timer Presets
Edit the duration picker in `TimerScreenContent.kt`

### Changing Reminder Intervals
Modify `ChecklistItem.ReminderOffset` enum in `ChecklistItem.kt`

### App Colors/Branding
Modify `Color.kt` and `Theme.kt` in `ui/theme/`

### Notification Sounds
Place `.ogg` files in `res/raw/` and reference in `NotificationManager.kt`

## Troubleshooting

### Notifications Not Appearing
1. Check **Settings → Apps → TimerApp → Notifications** → Allow notifications
2. Ensure **Battery optimization** is set to "Unrestricted" for TimerApp
3. Check **Do Not Disturb** settings
4. For Android 12+: Settings → Apps → TimerApp → Permissions → "Alarms & reminders" → Allow

### Timers Stop in Background
1. Ensure Foreground Service notification is visible (ongoing notification)
2. Check battery optimization settings
3. On some OEM skins (MIUI, OneUI, etc.): Enable "Auto-start" for TimerApp in security settings

### Build Errors
- **Room schema export**: Ensure `exportSchema = false` in `@Database`
- **Kotlin version**: Match `kotlin-gradle-plugin` version with `composeCompilerVersion`
- **Gradle sync**: Invalidate caches → File → Invalidate Caches / Restart

## Testing Checklist

- [ ] Create timer → Start → Background app → Verify notification fires
- [ ] Create stopwatch → Start → Lock screen → Verify continues running
- [ ] Create checklist item with 1min due → Verify critical notification
- [ ] Reboot device → Open app → Verify timers/alarms rescheduled
- [ ] Complete checklist item from notification → Verify marked done
- [ ] Snooze timer from notification → Verify 5min reschedule

## Privacy

- **No network access** - completely offline
- **No analytics** - no tracking
- **No accounts** - no login required
- **Local notifications only** - no push server (FCM)
- **Data stays on device** - Room database local storage

## License

MIT License - Feel free to use and modify for personal or commercial projects.

---

Built with Kotlin, Jetpack Compose, Room, and ❤️ for Android 14+