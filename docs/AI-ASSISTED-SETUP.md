# Reproduce the project with an AI assistant

This is a staged workflow for Codex, Claude Code, Antigravity, Grok, or another coding assistant. Product capabilities and integrations differ: use a terminal-enabled environment for ADB work, or run the suggested commands yourself if using a chat-only interface. No special paid model or vendor-specific prompt syntax is required by this project.

## 1. Start with your hardware and desired outcome

Clone the repository, open it in the assistant's working environment, and provide:

- TV brand/model, actual Android version and firmware build.
- External streamer and receiver/soundbar models.
- Exact HDMI/optical wiring.
- What should remain functional: power, volume, Home, Source, navigation, Settings.
- Your operating system and whether the Android SDK/JDK are already installed.

Use this prompt:

> I want to repurpose my existing Android TV as a simple input-selection display. I use an external streaming device. Read this repository's README, source, INSTALL guide and licence. Inspect my setup before proposing changes. Keep power, volume, navigation, Home, Source and Settings working. First inventory the TV and save a rollback plan. Do not root the TV, flash firmware, delete system apps, or apply a generic debloat list. Explain device-specific assumptions. Do not claim success until the actual UI and physical remote have been checked.

## 2. Connect ADB and inventory first

Enable developer/network debugging using the TV's own settings, connect on the same trusted LAN, and accept the debugging prompt on the TV. Ports and pairing vary by firmware. Use the TV's displayed address, not an address from somebody else's example.

```text
adb connect <TV_IP>:<ADB_PORT>
adb devices -l
adb -s <TV_IP>:<ADB_PORT> shell getprop ro.product.model
adb -s <TV_IP>:<ADB_PORT> shell getprop ro.build.version.release
adb -s <TV_IP>:<ADB_PORT> shell getprop ro.build.display.id
adb -s <TV_IP>:<ADB_PORT> shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
adb -s <TV_IP>:<ADB_PORT> shell pm list packages -d
adb -s <TV_IP>:<ADB_PORT> shell settings get secure enabled_accessibility_services
adb -s <TV_IP>:<ADB_PORT> shell dumpsys tv_input
```

Save results locally. They can contain personal network/device information; do not commit the raw files.

## 3. Adapt the launcher, without disabling the existing Home app yet

> Compare apps/launcher with my TV's exposed input services and playback activities. This code currently targets Xiaomi/MediaTek. Discover the correct components for my firmware, rather than guessing package names. Adapt only the necessary input and remote mappings, preserve upstream attribution, build the APK, and launch it directly before making it the default Home. Keep my original Home component recorded for rollback.

Validate every input and the Settings shortcut. A TV firmware label such as Connected/Standby is not proof that a source is playing video.

## 4. Test the real remote

> Inspect the current key filter. Identify my remote's actual device name and emitted key codes. Map Source to the custom input screen and suppress only the shortcut buttons I request. Preserve Back, Home, power and volume, including press-and-hold/release. Test the physical remote; injected ADB key events may follow a different firmware route. Do not enable screen-content retrieval just to filter buttons.

On the Xiaomi setup, a dead Source button was caused by the firmware trying to open a disabled stock-launcher input panel. The fix used the existing accessibility key filter, not a firmware patch. Other TVs may behave differently.

## 5. Make Home the default and verify a restart

Use the commands in INSTALL only after the direct-launch tests pass. Ask the assistant to capture screenshots and record what was actually tested. Keep the stock launcher installed while testing.

Optional package cleanup is a separate decision. An assistant should identify each package and its dependencies, save its prior state, and produce exact restore commands before disabling it. Do not disable the TV input stack, Settings, Bluetooth/remote services, keyboard, CEC, firmware updater or unknown system components based on their names alone.

## 6. Optional ARC Volume shortcut

The companion [ARC Volume guide](https://github.com/adi2d2-sg/android-tv-arc-volume/blob/main/docs/AI-ASSISTED-SETUP.md) covers the receiver overlay.

## 7. Prepare a shareable result

> Review the diff and release contents for private keys, credentials, local paths, IP/MAC addresses, receiver identities, raw logs, settings backups and personal information. Preserve licence notices and distinguish source modifications from upstream work. Give me build/install/rollback instructions, actual screenshots, and a verification report. Do not upload the backup files or my local signing key.

Keep screenshots of the app UI separate from proof of performance. A screenshot does not demonstrate reboot persistence, reliable audio, power savings or absence of telemetry.
