<div align="center">

# 🐍 SnakePilot-Agent

**An on-device Android agent that watches Snake.io and steers your snake.**

[![Android CI/CD](../../actions/workflows/android.yml/badge.svg)](../../actions/workflows/android.yml)
![Platform](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)
![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4)
![Status](https://img.shields.io/badge/status-experimental%20MVP-orange)

No server · No cloud AI · No internet permission

</div>

> [!WARNING]
> Automating play, especially in Ranked, is unfair to other players, likely breaks the game's terms and can get your account banned. This is an experimental project, **not yet tested on a real device**, and it guarantees nothing. It is not affiliated with Snake.io or its makers.

## ✨ Features

| Feature | What it does |
|---|---|
| 👁️ Screen capture | Reads frames through Android MediaProjection, after you approve it |
| 🎯 Detection | Finds the player, food and obstacles using lightweight pixel analysis |
| 🧭 Steering | Scores 36 headings for risk, food and smoothness |
| 🕹️ Touch control | Drives the in-game joystick through an AccessibilityService |
| 🔍 Live preview | Shows danger (red), food (green) and heading (yellow) |
| 🧪 Test mode | Capture without gestures, until you turn the bot on |
| 🚀 Escape boost | Experimental, off by default |
| 🛑 Auto-off | Turns the bot off after about 2 s without finding your snake |

## ⚙️ How it works

```mermaid
flowchart LR
    A[Game screen] --> B[MediaProjection<br/>320 px frames]
    B --> C[Brain<br/>detect + plan]
    C --> D[Dashboard preview]
    C --> E{Bot ON and<br/>game in front?}
    E -- yes --> F[Joystick gesture]
    E -- no --> G[Release touch]
```

## 📲 Install

1. Open the **Actions** tab, pick the latest green run and download **debug-apk**. Tagged versions are also under **Releases**.
2. Unzip it and install the APK. Allow "install unknown apps" if Android asks.
3. Debug builds from CI get a new signing key each run, so uninstall the old version before updating.

## 🚀 Quick start

1. Open **SnakePilot Agent** and tap **1. Enable accessibility**. On Android 13+ you may first need *App info → ⋮ → Allow restricted settings*.
2. Tap **2. Start capture** and choose **Entire screen**.
3. In Snake.io, select **Joystick** controls. Use a **dark/black snake skin**, because that is how the agent finds you.
4. Test first: play by hand with the bot off, then return to the app and check the preview and status.
5. Enter a match in landscape and tap **BOT** at the top of the screen.
6. Tap **BOT** again to pause. **Stop** in the app ends capture.

## 🎛️ Settings

| Setting | Default | Range | Purpose |
|---|---|---|---|
| Safety margin | 0.07 | 0.03 – 0.15 | Higher keeps further from obstacles |
| Joystick X | 0.13 | 0.05 – 0.40 | Joystick position, as a fraction of screen width |
| Joystick Y | 0.72 | 0.50 – 0.95 | Joystick position, as a fraction of screen height |
| Escape boost | Off | On / Off | Boost when danger is close and the way ahead is clear |

## 🛠️ Build from source

Requirements: **JDK 17** and **Android SDK 35** (or a recent Android Studio).

```bash
./gradlew testDebugUnitTest lintDebug
./gradlew assembleDebug
```

APK output: `app/build/outputs/apk/debug/`. To use your own package id, add `-PappId=your.id`.

## 🤖 CI/CD

| Trigger | Result |
|---|---|
| Push, pull request, manual run | Tests, lint, debug APK artifact |
| Tag `v*` | The above, plus a GitHub Release |

```bash
git tag v0.1.0
git push origin v0.1.0
```

Release signing with your own keystore is not set up.

## 📁 Project structure

```
SnakePilot-Agent/
├── .github/workflows/android.yml   # CI/CD
├── app/src/main/java/com/karan/snakeagent/
│   ├── MainActivity.kt             # Dashboard and settings
│   ├── CaptureService.kt           # Screen frames and control loop
│   ├── Brain.kt                    # Detection and path planning
│   ├── TouchService.kt             # Gestures and BOT button
│   └── Agent.kt                    # Shared state and event log
├── app/src/test/                   # Unit tests
└── docs/                           # Plan and limitations
```

## 🔒 Privacy

Frames are processed on your phone and are not saved or uploaded. The app has no internet permission. The accessibility service is used for gestures, the BOT button and knowing whether Snake.io is in front.

## 🧯 Troubleshooting

| Problem | Try this |
|---|---|
| Snake does not move | Check Joystick mode, the X/Y sliders and that BOT is ON. The expected game package is `com.amelosinteractive.snake` (`TouchService.GAME`) |
| "Detection uncertain" | Use landscape and a dark skin. Otherwise tune the thresholds in `Brain.kt` |
| Accessibility is greyed out | Allow restricted settings from App info |
| CI fails with HTTP 429 | A download server is rate limiting. Re-run the job later |

## ⚠️ Known limitations

- Obstacles under the score, leaderboard, joystick and boost button are not seen.
- Arena boundary detection is untested.
- No score reading, menu navigation or auto-restart.
- Motion prediction and boost are experimental.

See [docs/KNOWN_LIMITATIONS.md](docs/KNOWN_LIMITATIONS.md) and the [implementation plan](docs/IMPLEMENTATION_PLAN.md).

## 🗺️ Roadmap

- [x] Capture, preview, basic steering, unit tests, CI/CD
- [ ] Test on a real device and calibrate detection
- [ ] Arena boundary detection
- [ ] Better death detection, motion prediction and boost
