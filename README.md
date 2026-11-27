# Stride

A small, fast, open-source step + workout tracker for Android, built with plain
Kotlin and the Android View system — no Compose, no heavy libraries.

Dark by default, cream cards, one accent colour you choose, and a liquid rest
timer. Everything lives on the device; nothing is uploaded anywhere.

## Features

- **Step counter** — reads the phone's hardware step sensor (`TYPE_STEP_COUNTER`)
  from a foreground service, so counting continues with the app closed. Uses
  almost no battery: the sensor is hardware-batched by the OS.
- **Workouts** — build your own exercise list with sets, reps, rest time and
  superset groups. Each set is its own card in the session screen, so it is
  always clear which set you are logging.
- **Weights on/off** — Stride ships in **bodyweight mode** for calisthenics. Turn
  on *Settings → Weights* and every exercise gains an adjustable load (2.5 kg
  steps), shown in the plan, the session and the set cards. Turn it back off and
  the numbers disappear again; nothing is deleted.
- **Hydration** — bottle fill animation, glass log, and reminders through
  WorkManager (minimum 15 minutes, Android's limit for periodic work).
- **Settings** — profile photo and name, motion speed, haptics, accent colour,
  step and water goals, one-tap reset.
- **Stats** — seven day step chart and session history.

## Requirements

- Android 9 (API 28) or newer
- A step counter sensor for automatic step counting (manual `+500` / `+2k`
  buttons work everywhere)
- `ACTIVITY_RECOGNITION` permission on Android 10+ for the sensor
- `POST_NOTIFICATIONS` permission on Android 13+ for reminders and the
  foreground notification

## Build

```bash
# debug
gradle assembleDebug

# release (signed with the debug key — replace with your own keystore before publishing)
gradle assembleRelease
```

The APK lands in `app/build/outputs/apk/`.

Every push builds both variants on GitHub Actions; the APKs are attached to the
workflow run as the `stride-apks` artifact.

## Project layout

```
app/src/main/java/io/github/itsrawdevvvvvv/stride/
  Store.kt            state + JSON persistence (SharedPreferences)
  MainActivity.kt     five-tab shell with the floating dock
  TodayFragment.kt    steps, trail, hydration strip
  TrainFragment.kt    plan list, start workout
  SessionActivity.kt  set cards, rest blob timer, summary
  WaterFragment.kt    bottle, glasses, reminder
  StatsFragment.kt    week chart + history
  SettingsFragment.kt profile, weights toggle, motion, accent, goals
  ExerciseSheet.kt    add/edit an exercise
  StepService.kt      foreground step sensor service
  WaterWorker.kt      WorkManager hydration reminders
  views/              TrailView, BottleView, BlobView, BarsView (canvas drawn)
```

## License

MIT — see [LICENSE](LICENSE).
