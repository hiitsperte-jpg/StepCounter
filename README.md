# Step Counter

Counts real steps with the phone's pedometer sensor and writes them into Health Connect, so fitness apps that read Health Connect (WeWard and friends) see your walking.

## Features

- Real pedometer counting: reads the TYPE_STEP_COUNTER sensor, survives reboots by tracking the counter baseline
- Writes synced steps into Health Connect with timestamps
- Auto-sync every minute while the app is open, plus sync on app close
- Manual "log steps" dialog for steps walked without the phone
- Health Connect state card: connected / permission needed / update required / unavailable, with diagnostics
- Permission rationale activity for the Health Connect review flow
- Built-in crash log (last 200 KB kept on external storage, shown in-app)
- Material 3 dark theme, splash screen, amber-on-charcoal palette

## Permissions

- ACTIVITY_RECOGNITION (the pedometer)
- Health Connect read + write steps

It never invents or inflates steps.

## Build

```
./gradlew assembleDebug
```

Needs JDK 17, Android SDK 36 and the Kotlin/Compose toolchain (AGP 8.9.1, Kotlin 1.9.24, Compose BOM 2024.09.02). minSdk 29, targetSdk 34.

## Releases

Push a commit to `main` whose message contains `[release]` and CI builds the debug APK, packages a source zip and publishes both to a GitHub release.

MIT License, (c) 2026 Matthew.
