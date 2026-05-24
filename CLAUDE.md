# Tummy Time — Project Guide

## What this is
An Android baby-care app for tracking tummy time sessions. Two parents (Jenny and Ryan, plus any added caretakers) share real-time data via Firebase Firestore. No login — each parent taps their avatar to self-report who did the session.

## Tech stack
- **Language**: Kotlin 2.2.10
- **UI**: Jetpack Compose (BOM 2025.09.00), Material3
- **Architecture**: MVVM — single `MainViewModel` backed by `FirestoreRepository`
- **Backend**: Firebase Firestore (real-time listeners → Kotlin Flows → StateFlow)
- **Build**: AGP 9.2.1, Gradle 9.4.1, minSdk 24, targetSdk 36

## Key design decisions

### No Firebase Storage
Photos are compressed to 256px JPEG (75% quality, ~10–30KB), base64-encoded, and stored directly in the Caretaker Firestore document. Stays well under Firestore's 1MB doc limit. Avoids requiring Firebase Storage setup.

### No audio files
The completion alarm is synthesized at runtime via `AudioTrack` — a C-major arpeggio (C5-E5-G5-C6-G5-C6-E6) using sine waves with harmonics and an attack-decay envelope. No `.ogg` or `.mp3` assets needed.

### Timer runs in a foreground service
`TimerService` (foreground service, type `specialUse`) owns the tick loop and `AlarmPlayer`. It exposes `TimerService.state: StateFlow<TimerServiceState>` from a companion object so `TimerScreen` can observe it. Elapsed time is derived from `System.currentTimeMillis() - startedAt` (not a counter) so it stays accurate even when the device is backgrounded. The service is started by `TimerScreen` and stopped when the user taps Done or confirms an early stop.

The `specialUse` type (rather than `health`) is used because it avoids Google Play review requirements for health-adjacent permissions. It requires the `FOREGROUND_SERVICE_SPECIAL_USE` normal permission and a `<property android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE">` element inside the `<service>` tag describing the use case.

### Session logging — single source of truth
`vm.logSession()` is called **only** from `TimerScreen`'s Done button (completed) or the early-stop dialog confirm (incomplete). The timer service never logs sessions itself. Do not add a second log call anywhere.

### Overtime tracking
When the timer reaches the goal, the service keeps ticking. `TimerScreen` switches the arc to full green and shows `+MM:SS` bonus time counting up. The Done button logs one completed session with the full `durationSeconds` (goal + bonus). History and today's progress reflect the real total minutes, while instance count remains 1 per session.

### Today's progress is derived
`todayProgress` in `MainViewModel` is computed from the `sessions` StateFlow filtered to today's date. Clearing all sessions automatically resets today's progress — no separate clear needed.

### Splash screen
Uses `androidx.core:core-splashscreen:1.0.1`. Theme `Theme.TummyTime.Splash` (parent `Theme.SplashScreen`) is set on the `<activity>` in the manifest. `installSplashScreen()` is called in `MainActivity.onCreate()` before `super.onCreate()`. Background color `#A8D8EA` matches Mira's light-blue background.

### App icon / splash image
Custom cartoon baby image `Mira_Icon.png` (stored in project root for reference). Generated into all `mipmap-*` densities via Android Studio Image Asset Studio. The `mipmap-anydpi-v26/ic_launcher.xml` adaptive icon references `@mipmap/ic_launcher_foreground` (webp) as both foreground and monochrome layers.

### Notification icon must NOT be an adaptive icon
`R.mipmap.ic_launcher` resolves to the adaptive icon XML on API 26+ and causes `RemoteServiceException: Bad notification posted`, crashing the app. The service uses `R.drawable.ic_notification` — a plain white monochrome vector (clock symbol) that is safe for notification small icons on all API levels.

## File map

```
app/src/main/java/com/babycare/tummytime/
├── TummyTimeApp.kt             # Application class — FirebaseApp init + notification channel creation
├── MainActivity.kt             # installSplashScreen(), enableEdgeToEdge(), TummyTimeTheme + Navigation
├── data/
│   ├── Models.kt               # Caretaker, Quota, Session data classes + DateUtil
│   └── FirestoreRepository.kt  # Firestore collections, Flow adapters, CRUD + clearAllSessions()
├── viewmodel/
│   └── MainViewModel.kt        # StateFlows, groupHistory(), todayProgress, clearAllSessions()
├── sound/
│   └── AlarmPlayer.kt          # AudioTrack sine-wave arpeggio alarm
├── timer/
│   └── TimerService.kt         # Foreground service (health type): tick loop, alarm, notification,
│                               #   TimerServiceState + companion StateFlow
└── ui/
    ├── Navigation.kt            # Bottom nav (home/history/caretakers/settings) + timer route
    ├── components/
    │   └── Common.kt            # CaretakerAvatar (base64 photo or initial letter)
    ├── theme/
    │   ├── Color.kt             # BabyPink, BabyBlue, BabyMint, BabyPeach, Cream, etc.
    │   └── Theme.kt             # TummyTimeTheme lightColorScheme + SkyBrush gradient
    └── screens/
        ├── HomeScreen.kt        # Today progress card, caretaker picker, Start button
        ├── TimerScreen.kt       # Observes TimerService.state; starts/stops service; logs session
        ├── HistoryScreen.kt     # Day-grouped history, quota-hit highlighting, clear history
        ├── CaretakersScreen.kt  # Add/edit/delete caretakers, photo picker, color palette
        └── SettingsScreen.kt    # Quota config (minutes per session × sessions per day)

app/src/main/res/
├── drawable/
│   ├── ic_launcher_foreground.xml   # Baby face vector (kept for legacy/drawable reference)
│   └── ic_notification.xml          # White clock vector — used as notification small icon
├── mipmap-*/
│   ├── ic_launcher.webp             # App icon (all densities, generated by Image Asset Studio)
│   ├── ic_launcher_foreground.webp  # Foreground layer
│   └── ic_launcher_round.webp       # Round variant
├── mipmap-anydpi-v26/
│   └── ic_launcher.xml              # Adaptive icon (references @mipmap/ic_launcher_foreground)
└── values/
    └── themes.xml                   # Theme.TummyTime + Theme.TummyTime.Splash
```

## Firestore collections
- `caretakers` — ordered by `createdAt`
- `sessions` — ordered by `startedAt` DESC, limited to 500
- `config/quota` — single document with `sessionMinutes`, `sessionsPerDay`, `updatedAt`

Proguard keeps all `com.babycare.tummytime.data.**` classes for Firestore reflection (`app/proguard-rules.pro`).

## Manifest permissions
- `INTERNET`, `WAKE_LOCK`, `VIBRATE` — original
- `FOREGROUND_SERVICE` — required to start foreground services (API 28+, normal permission)
- `FOREGROUND_SERVICE_SPECIAL_USE` — required for `specialUse` foreground service type (API 34+, normal permission)
- `POST_NOTIFICATIONS` — declared for notification display; runtime grant not enforced in code (foreground service notifications are exempt on API 33, silently hidden on API 34+ if denied)

The manifest also includes a `<queries>` block for `com.google.android.gms` and `com.android.vending` (Google Play Services visibility on API 30+).

## Known issues / past fixes
- **Startup crash**: Was a hot-deploy artifact after major Gradle/AGP version bumps. Clean install resolves it.
- **Double session logging**: Fixed — `vm.logSession()` is called only from `TimerScreen` button handlers.
- **Deprecated `Divider`**: Use `HorizontalDivider()` instead.
- **Custom `asImageBitmap` extension**: Don't write a private extension — import `androidx.compose.ui.graphics.asImageBitmap` directly.
- **Notification adaptive icon crash**: `R.mipmap.ic_launcher` on API 26+ is an adaptive icon XML, which causes `RemoteServiceException` when used as a notification small icon. Always use `R.drawable.ic_notification` for the service notification.
- **Foreground service type**: Changed from `health` → `specialUse` to avoid Google Play health-permission review. The `<service>` tag requires a `<property android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE">` child element, and `ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE` must be passed to `startForeground()` on API 34+.

## Firebase setup (for new phones)
1. Download `google-services.json` from the Firebase console and place it in `app/`.
2. Open Firestore in the Firebase console → Rules → set `allow read, write: if true;` (dev mode).
3. Install the APK on the second phone — it reads from the same Firestore project automatically.
