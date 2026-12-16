# Input Home for Android TV

An input-first launcher for an older Android TV. Pick HDMI, AV or tuner with the D-pad, or open the TV's Settings. The optional accessibility service maps the physical Source button to the input screen on supported firmware.

## Why I made this

My displays still worked, but their built-in software had stopped keeping up. I moved streaming to external devices and simplified what the TVs themselves needed to do.

| TV | Built-in OS in my setup | External streaming device |
|---|---|---|
| iFFALCON 43-inch 4K | Android 9 | Google Chromecast 4K |
| Xiaomi TV P1S 65-inch | Android 11 | Xiaomi TV Box S 3rd Gen |

These are the owner's reported configurations. Firmware and Android versions must be checked on each target TV; older diagnostic records from this project contain different versions from earlier configurations.

Rather than replacing one smart launcher with another, I wanted an input-selection screen. Streaming apps run on the external device. Power, volume, navigation and access to Android Settings remain available.

## Screenshots

![Xiaomi input launcher with ARC Volume and Settings shortcuts](docs/screenshots/xiaomi-input-launcher.png)

![Earlier iFFALCON input launcher with HDMI 2 focused](docs/screenshots/iffalcon-input-launcher.png)

The Xiaomi build uses MediaTek TV input services. The TCL build uses TCL TV input services and was tested on a BeyondTV2 running Android 9. The iFFALCON capture shows an earlier port.

## What it does

- Uses Android TV Input Manager to enumerate inputs exposed by the TV firmware.
- Provides D-pad navigation, input switching, connection labels and last-selected-input focus.
- Opens the TV's Android Settings.
- Opens the optional ARC Volume app from a shortcut beside Settings.
- Uses a companion accessibility service to map the physical Input/Source key to the custom screen.
- Blocks Netflix/Prime shortcut keys on recognised Xiaomi remotes while preserving volume hold behaviour.

The TV's normal power and Home handling remain in use. The accessibility service requests key-event filtering, not screen-content retrieval. The launcher has no Internet permission.

The Xiaomi build reads inputs from `com.mediatek.tvinput` and opens them through `com.mediatek.wwtv.tvcenter`. The TCL build uses `com.tcl.tvinput` and `com.tcl.tv`. Netflix and Prime Video shortcut filtering is specific to the Xiaomi build.

## Build and try it

Install PowerShell 7, JDK 17, Android SDK Platform 34, and Build-Tools 34.0.0. Install Android Platform-Tools for ADB.

~~~powershell
pwsh ./scripts/build.ps1 -AndroidSdkRoot "/path/to/Android/Sdk" -JavaHome "/path/to/jdk-17"
~~~

The signed development APK is written to **build/launcher/launcher.apk**. Keep the development signing key in **.local/** for future updates. Try input selection and Settings before changing your default Home app. Follow the [install and rollback guide](docs/INSTALL.md).

For a TCL BeyondTV2, add `-Variant TCL` to the build command. The APK is written to `build/launcher-tcl/launcher-tcl.apk`. The TCL Home screen has an ARC Volume shortcut beside Settings. From an input tile, press Up, Left, then OK.

The [AI setup guide](docs/AI-ASSISTED-SETUP.md) has prompts for adapting this launcher with Codex, Claude Code, Antigravity, and Grok. The optional ARC Volume shortcut requires the separate [ARC Volume helper](https://github.com/adi2d2-sg/android-tv-arc-volume).

Adapted from [Gathin23/cleanyourtv](https://github.com/Gathin23/cleanyourtv) with Codex assistance. See the [MIT licence](LICENSE) and [third-party notices](THIRD_PARTY_NOTICES.md).
