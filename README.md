# Lock Screen

**English** | [简体中文](README.zh-CN.md)

<p align="center">
  <img src="docs/icon.png" width="128" alt="Lock Screen app icon" />
</p>

**Tap the home screen icon to lock your Android phone.**

- 🔒 Locks instantly with no visible window, animation, or entry in Recents.
- 🌏 Supports English, Simplified Chinese, and Traditional Chinese. The app follows your system language, or you can choose a different language for it on Android 13 and later.
- 🎨 The Material 3 Expressive icon pairs a cookie shape with a Material Symbols lock and supports themed icons on Android 13 and later. The setup screen supports dark mode and uses colors from your wallpaper on Android 12 and later.
- 📦 Written in Kotlin using the Android framework and Kotlin standard library. The app requests no network permission and collects no data.
- ✅ Passed automated checks on Android 15 (API 35) and Android 16 (API 36) emulators. Tests also covered installing the APK from a file manager, allowing restricted settings, and enabling accessibility.

## Screenshots

| English | Simplified Chinese | Traditional Chinese | Long-press shortcut |
| --- | --- | --- | --- |
| <img src="docs/setup_en.png" width="200" alt="Setup in English" /> | <img src="docs/setup_zh.png" width="200" alt="Setup in Simplified Chinese" /> | <img src="docs/setup_zh_hant.png" width="200" alt="Setup in Traditional Chinese" /> | <img src="docs/shortcut.png" width="200" alt="Settings shortcut on the home screen" /> |

## Download

Download and install `LockScreen-vX.Y.Z-arm64-v8a.apk` from the [latest release](https://github.com/ywenhao/lock-screen/releases/latest).

- Requires Android 9 (API 28) or later
- Release builds target arm64-v8a (ARMv8) devices

## First run

Tap the icon to open the setup screen. Enable **one** of the two methods.

| Method | Benefits | What to know |
| --- | --- | --- |
| **Accessibility service (recommended)** | Uses Android’s “Lock screen” action so fingerprint and face unlock keep working. | Reads no screen content and receives no accessibility events. |
| Device admin | Works without a background service. | The next unlock requires your PIN, pattern, or password. Deactivate device admin before uninstalling. |

Once you’ve granted access, tap the icon to lock your phone. If both methods are on, the app tries accessibility first.

To check the status or deactivate device admin, **long-press the icon and select Settings**.

> [!TIP]
> **Seeing “Restricted setting”, “App was denied access”, or a disabled switch?** Android 13 and later may restrict accessibility for apps installed from an APK.
> Try to turn on the service once. After Android blocks the attempt, tap **Open App info** on the setup screen, then select **⋮ → Allow restricted settings**. Return to the accessibility settings and try again.
> On stock Android 15 and 16, device admin worked without this extra step after installation from a file manager.

## FAQ

- **Why does one-tap locking stop working after I clear recent apps?** Long-press the icon, select **Settings**, and check **Accessibility service**.
  - **Off** — Tap **Turn on** and enable Lock Screen again in Android’s accessibility settings. [Android requires you to enable the service yourself](https://developer.android.com/reference/android/accessibilityservice/AccessibilityService#lifecycle).
  - **Not running** — Access is still enabled, but the service hasn’t connected. Wait a moment and try again. If it still fails, tap **Manage** and turn the service off and back on.
  - If this keeps happening, try excluding Lock Screen from cleanup, allowing autostart, or setting battery usage to **Unrestricted** where available. You can also enable **Device admin** as a fallback. When it locks the screen, the next unlock requires your PIN, pattern, or password.

  On an **HONOR X30 (MagicOS 7.1, Android 13)**, open Lock Screen settings, go to Recents, then **swipe down on the Lock Screen card until a padlock appears at the top**. With the card locked, the accessibility service stayed connected after **Clear all** and one-tap locking still worked in v1.0.1.

  On this phone, swiping away the unlocked card caused the system to force-stop the app and disable its accessibility service. Hiding the card alone didn’t prevent **Clear all** from doing the same. Use Back or Home to leave setup and keep the card in Recents.

  On Android 15 and 16 emulators, one-tap locking still worked after swiping away the card or tapping **Clear all**, with no card lock needed. Tapping **Force stop** in App info disabled the service on both.

- **Why does Android ask for full control of my device?** Android shows this warning for accessibility services. Lock Screen only uses the system lock action. It receives no accessibility events and reads no window content.
- **What if I use Advanced Protection on Android 16?** Use device admin. Advanced Protection blocks accessibility services that aren’t classified as accessibility tools.

## Uninstall

If you activated device admin, long-press the icon and select **Settings → Deactivate**. Then uninstall the app as usual.

## Build

Requires JDK 17 and Android SDK platform 36.

For local testing without a release key, run `./gradlew assembleRelease -PallowDebugSigning` to sign the APK with the debug key.

For a release build, create `keystore.properties` in the project root with your signing key details. Keep this file out of version control. Without it, the release build fails unless you explicitly allow debug signing.

```properties
storeFile=keystore/lockscreen-release.jks
storePassword=******
keyAlias=lockscreen
keyPassword=******
```

```bash
./gradlew assembleRelease
# Output: app/build/outputs/apk/release/app-release.apk
```

## Emulator verification

Start an Android 15 or 16 emulator, then run the verification script.

```bash
scripts/verify_emulator.sh            # Run on all connected emulators
scripts/verify_emulator.sh app.apk emulator-5554
```

The script installs the APK, checks the setup screen in Chinese and English, and tests both locking methods. It verifies that accessibility takes priority when both methods are enabled, deactivates device admin through the setup screen, and checks the crash log.

By default, the script only runs on `emulator-*` devices. Pass a physical device’s serial number explicitly to include it. The script changes only this app’s entry in the list of enabled accessibility services and restores the original list on exit.

## About arm64-v8a

The app is pure Kotlin with no native libraries (`.so`), so the same APK runs on ARMv8 phones and x86_64 emulators. The build sets `abiFilters` to `arm64-v8a` and the release APK uses that name.

## Privacy

The app requests no network permission and collects or uploads no data. The accessibility service only performs `GLOBAL_ACTION_LOCK_SCREEN` and is configured to receive no events and read no window content.

## License

[MIT](LICENSE)
