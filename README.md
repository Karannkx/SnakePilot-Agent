# Snake Agent (MVP)
On-device Android agent that watches Snake.io via MediaProjection and steers through an AccessibilityService. No server, no network permission, no uploads.

**Warning:** automating play, especially Ranked, likely breaks the game's terms and can get you banned. It is untested on a real device and guarantees nothing.

## Build
Needs JDK 17 and Android SDK 35. Run `./gradlew testDebugUnitTest assembleDebug`, or open in Android Studio. APK: `app/build/outputs/apk/debug/`. Package id: add `-PappId=your.id`.

## GitHub CI/CD
1. `git init && git add . && git commit -m init`, then push to a new repo. Run `git update-index --chmod=+x gradlew` if needed.
2. Each push/PR/manual run tests, lints and builds; download `debug-apk` under Actions.
3. `git tag v0.1.0 && git push origin v0.1.0` publishes a GitHub Release with the APK.

Releases are debug-signed, with a new key on each CI run, so uninstall before upgrading. Release signing (keystore in GitHub Secrets) is not set up.

## Use
Install the APK, enable the accessibility service (Android 13+ may first need App info > Allow restricted settings), start capture and choose the entire screen. In Snake.io pick **Joystick** controls, enter a match yourself, then tap **BOT**. To stop, tap BOT again or use Stop.

## Layout
`Brain.kt` detection and planning; `CaptureService.kt` frames; `TouchService.kt` gestures and overlay; `MainActivity.kt` dashboard.

## Troubleshooting
- No movement: check the package name `TouchService.GAME` matches your install, and adjust the joystick sliders.
- "Detection uncertain": colour thresholds in `Brain.kind` need tuning.
