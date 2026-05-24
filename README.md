# Tummy Time

A baby-themed Android app that helps multiple caretakers stay accountable for daily tummy time. Built with Kotlin, Jetpack Compose, and Firebase Firestore so sessions sync in real-time across phones.

## Features

- Configurable daily quota (minutes per session × sessions per day)
- Home screen with today's progress: sessions complete, total minutes, sessions left
- Pick a caretaker, tap **Start Tummy Time**, big countdown ring
- Cheerful generated melody plays when the timer hits zero (no audio file needed)
- Stop early → session is logged as **incomplete**
- History grouped by day; days that hit quota are highlighted
- Family screen: Jenny and Ryan pre-created, add more caretakers, upload a profile photo (stored as compressed JPEG in Firestore)
- Real-time sync between devices — both parents see the same data

## Tech stack

- Kotlin 2.0.21, Jetpack Compose (BOM 2024.12.01), Material 3
- Firebase Firestore (BOM 33.7.0)
- AndroidX Navigation Compose
- Photo upload via `ActivityResultContracts.PickVisualMedia`, compressed to 256px JPEG and base64-encoded into the caretaker's Firestore doc (no Firebase Storage setup required)
- Cheerful alarm: synthesized C-major arpeggio rendered with `AudioTrack` so the app ships with no audio assets

## One-time setup

### 1. Create a Firebase project

1. Open the [Firebase console](https://console.firebase.google.com/) and click **Add project**. Name it anything (e.g. `tummy-time`).
2. In the project, click the Android icon to **Add an Android app**.
3. Use **package name**: `com.babycare.tummytime`
4. Skip the SHA-1 (not needed — no auth).
5. Click **Register app**, then **Download `google-services.json`**.
6. Place that file at: `app/google-services.json` in this project.

### 2. Enable Firestore

1. In the Firebase console, go to **Build → Firestore Database → Create database**.
2. Pick a region (e.g. `us-central1`) and start in **production mode**.
3. Open the **Rules** tab and paste the rules below, then **Publish**:

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /{document=**} {
      allow read, write: if true;
    }
  }
}
```

> ⚠️ These rules are wide-open. Since the app has no login, anyone with `google-services.json` can read/write your DB. Don't share the file. For better security, add Firebase App Check or switch to anonymous auth later and tighten rules to `request.auth != null`.

### 3. Open in Android Studio

1. **File → Open** and select the `Tummy Time` folder.
2. Let Gradle sync. First sync downloads Gradle 8.10.2, AGP 8.7, and Compose deps — give it a few minutes.
3. Plug in your phone (USB debugging on) or start an emulator running Android 7.0+ (API 24).
4. Click ▶ **Run**.

### 4. Install on the second phone

After the app works on phone 1, just **Run** the same project on phone 2 (or share a debug APK: **Build → Build APK(s)** then transfer `app/build/outputs/apk/debug/app-debug.apk`). Both phones use the same `google-services.json`, so they'll see the same data in real time.

## How it works

- `data/Models.kt` — `Caretaker`, `Quota`, `Session` data classes (Firestore-compatible)
- `data/FirestoreRepository.kt` — three Firestore collections: `caretakers/`, `sessions/`, and `config/quota`. Uses snapshot listeners → Kotlin Flows so the UI updates instantly when the other parent logs a session.
- `viewmodel/MainViewModel.kt` — exposes StateFlows for caretakers, quota, sessions, today's progress. On first launch, seeds Jenny + Ryan and the default quota (5 min × 5).
- `ui/screens/` — five screens behind a bottom nav (Home, History, Family, Quota) plus the full-screen Timer.
- `sound/AlarmPlayer.kt` — synthesizes a five-note ascending C-major melody with a soft chime envelope. No audio file shipped.

## Editing the quota

Bottom nav → **Quota**. Increase or decrease minutes-per-session and sessions-per-day with the ± steppers. Both phones update in real time.

## Adding more caretakers

Bottom nav → **Family** → tap the **+** button. Set a name, pick a color, optionally upload a photo. Tap an existing caretaker's row to edit or delete; tap the camera badge on their avatar to change their photo.

## Known limitations / future ideas

- No background timer — if you swap apps the countdown keeps ticking only while the app is foregrounded. If you want the timer to survive backgrounding, we'd add a foreground service.
- No login → anyone with the APK can write. Fine for a family app, not fine if you publish.
- Alarm sound is synthesized. Want a specific lullaby? Drop a `.ogg` file into `app/src/main/res/raw/` and update `AlarmPlayer.kt` to use `MediaPlayer.create(context, R.raw.your_sound)`.
