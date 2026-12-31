# Tickle

A tiny, cute daily checklist for Android with a home-screen widget.
One list, the same every day. No accounts, no cloud, no notifications.
The app UI is in Ukrainian.

## Features

- One daily checklist; tap an item to check it (it stays in place, crossed out)
- The day resets at 05:00, so late-night ticks count for the previous day

More is on the way: editing and reordering, notes, time highlighting, history,
a widget, and settings with backup.

## Build

Requirements: JDK 17+ and the Android SDK (platform 37.2). Point Gradle at the SDK
with `ANDROID_HOME` or a `local.properties` file containing `sdk.dir=/path/to/Android/Sdk`.

```bash
./gradlew assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/app-debug.apk`.

Run the tests (JVM + Robolectric, no device needed):

```bash
./gradlew testDebugUnitTest
```

`Screenshots` renders the main screens to `app/build/screenshots/` for a quick look
without a phone.

## Install on a phone with adb

1. On the phone, enable **Developer options** (Settings → About phone → tap *Build number*
   seven times), then turn on **USB debugging**.
2. Connect the phone by USB and accept the "Allow USB debugging?" prompt.
3. Check that it is visible, then install:

```bash
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

`-r` reinstalls over an existing copy and keeps your data. Wireless debugging works too
(Developer options → Wireless debugging → `adb pair` / `adb connect`).

## Tech

Kotlin, Jetpack Compose (Material 3), Room, Jetpack Glance, minSdk 26.

### Data model

- `items` — the checklist as it is defined now (title, optional time and color tag, position).
- `day_entries` — one row per item per day, holding a copy of the item plus `done` and `note`.
  Rows are created when a day is first opened. Today's rows follow edits; past rows are never
  rewritten, so editing or deleting an item leaves history intact.
