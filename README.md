# Tickle

A tiny, cute daily checklist for Android with a home-screen widget.
One list, the same every day. No accounts, no cloud, no notifications.
The app UI is in Ukrainian.

## Features

- **One daily list.** Tap an item to check it; it stays in place, crossed out.
- **Edit mode** (pencil): add, edit and delete items, and drag them into a new order.
  Items have a title, an optional time and an optional pastel color tag.
- **One-time items.** A switch in the item form picks every day (default) or just today.
  A one-time item stays in that day's history but doesn't come back; edit mode marks it
  with a sparkle.
- **Notes.** Long-press an item to jot a short note for today ("did 120"); it shows
  in small text under the item.
- **Time highlights.** Timed items glow soft yellow from 30 minutes before to 30 minutes
  after their time, and turn soft rose if that window passes unchecked.
- **Day reset** at 05:00 by default (adjustable), so late-night ticks count for the
  previous day.
- **History** (calendar): fully done days are filled pink, partly done days are tinted.
  Tap a day to see its items and notes as they were. Editing or deleting items never
  changes past days.
- **Planning ahead** (same calendar): tap a coming day to see its everyday items and add,
  edit or delete one-time items just for it. Days with plans of their own get a little dot.
- **Widget** with today's unchecked items; tap an item's circle to check it, anywhere
  else to open the app. A tulip appears when everything is done.
- **Settings** (sliders icon in edit mode): light/dark, theme color (pink, green, lavender,
  blue, peach), day reset hour, and export/import of all data to a JSON file.

## How to use

| Where | Gesture | Does |
|---|---|---|
| List | tap | check / uncheck |
| List | long-press | today's note |
| Header | calendar | history and planning |
| Calendar | tap a coming day, then plus | plan something for that day |
| Calendar | tap an item with a sparkle | edit or delete the plan |
| Header | pencil | edit mode |
| Edit mode | tap | edit item (two taps on the trash deletes) |
| Edit mode | drag the dots, or long-press and drag | reorder |
| Edit mode | plus | new item |
| Edit mode | sliders | settings |
| Widget | tap an item's circle | check it |
| Widget | tap anywhere else | open the app |

## Build

Requirements: JDK 17+ and the Android SDK (platform 37.2). Point Gradle at the SDK
with `ANDROID_HOME` or a `local.properties` file containing `sdk.dir=/path/to/Android/Sdk`.

The release build is the one to install. It is small (about 2.5 MB) and fast, and it is
signed with your local debug key, so no keystore setup is needed:

```bash
./gradlew assembleRelease
```

The APK lands in `app/build/outputs/apk/release/app-release.apk`.
A debug build (`./gradlew assembleDebug`, output in `app/build/outputs/apk/debug/`) also works.

## Install on a phone with adb

1. On the phone, enable **Developer options** (Settings → About phone → tap *Build number*
   seven times), then turn on **USB debugging**.
2. Connect the phone by USB and accept the "Allow USB debugging?" prompt.
3. Check that it is visible, then install:

```bash
adb devices
adb install -r app/build/outputs/apk/release/app-release.apk
```

`-r` reinstalls over an existing copy and keeps your data. Wireless debugging works too
(Developer options → Wireless debugging → `adb pair` / `adb connect`).

Updates only install over the old app when both are signed with the same key. Builds use
the debug key in `~/.android/debug.keystore`, so keep that file. If you build on another
computer, export a backup first: the old app has to be uninstalled before the new one
will install.

To add the widget: long-press the home screen → Widgets → Tickle.

## Backup format

Settings → export writes one JSON file:

```json
{
  "app": "tickle",
  "version": 1,
  "exportedAt": "2026-12-31T09:00:00",
  "settings": { "resetHour": 5, "darkTheme": false, "accent": "Pink" },
  "items": [{ "id": 1, "title": "…", "time": 480, "color": 2, "position": 0, "onlyDate": null }],
  "entries": [{ "date": "2026-12-31", "itemId": 1, "title": "…", "position": 0, "done": true, "note": "…" }]
}
```

`time` is minutes after midnight, `color` is an index into the six pastel tags, and
`onlyDate` is set only for one-time items.
Import checks that the file is a Tickle backup, asks before replacing everything, then
restores it in a single transaction.

## Tests

Everything runs on the JVM with Robolectric, so no device is needed:

```bash
./gradlew testDebugUnitTest
```

The tests cover day and highlight math, storage and history safety, database migrations,
backup round trips,
the view model's day rollover, the Compose screens (including drag and drop) and the
widget. The `Screenshots` and `WidgetScreenshots` classes render every screen, in light
and dark, to `app/build/screenshots/`.

## Tech

Kotlin, Jetpack Compose (Material 3), Room, DataStore, Jetpack Glance, WorkManager,
kotlinx.serialization, [Reorderable](https://github.com/Calvin-LL/Reorderable). minSdk 26.

```
app/src/main/java/app/tickle/
  TickleApp.kt         app + tiny dependency container; keeps the widget in sync
  MainActivity.kt      theme and navigation between the three screens
  time/                logical day, highlight windows, minute ticker
  data/                Room entities and DAO, repository, settings, backup
  ui/today/            checklist, item form, notes, time picker
  ui/history/          calendar: history and planning ahead
  ui/settings/         settings
  ui/icons/            hand-drawn line icons as ImageVectors
  ui/theme/            light and dark pastel palettes
  widget/              Glance widget, check action, refresh scheduling
```

### Data model

- `items` holds the checklist as it is defined now: title, optional time and color tag,
  position, and `onlyDate` for one-time items, today's or planned ahead (dropped once their
  day is over).
- `day_entries` has one row per item per day, holding a copy of the item plus `done` and
  `note`. Rows are created when a day is first opened. Today's rows follow edits; past
  rows are never rewritten, so editing or deleting an item leaves history intact.

### Widget refresh

Any change to the database or settings while the app process is alive redraws the widget
at once: it is drawn in-process with Glance's `compose()` and handed to `AppWidgetManager`.
`GlanceAppWidget.update()` is avoided on purpose, since it runs every redraw as a background
job that Android may hold back while the app isn't on screen.

Changes caused by the clock (a highlight edge or the day reset) do use WorkManager, so
Android may delay those by a few minutes while the phone is idle.
