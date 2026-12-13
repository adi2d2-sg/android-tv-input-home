# Install and restore Input Home

Replace the placeholders with your TV's details. Connect with ADB and accept the debugging prompt on the TV. This build targets Xiaomi/MediaTek.

## Record the original Home first

```text
adb -s <TV_IP>:<ADB_PORT> shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
adb -s <TV_IP>:<ADB_PORT> shell settings get secure enabled_accessibility_services
```

Record the returned original Home component and existing accessibility services privately. Keep ADB available during the initial test. Do not disable the original launcher first.

## Input Home

```text
adb -s <TV_IP>:<ADB_PORT> install -r build/launcher/launcher.apk
adb -s <TV_IP>:<ADB_PORT> shell am start -n com.gathin.tvhome/.MainActivity
```

Test navigation, input switching and Settings. Only then select Input Home through the TV's default-app chooser, or on firmware that supports it:

```text
adb -s <TV_IP>:<ADB_PORT> shell cmd package set-home-activity --user 0 com.gathin.tvhome/.MainActivity
```

For physical Source/app-button handling, enable **Input Home app buttons** manually under the TV's Accessibility settings. It filters key events without screen-content access. Enabling it is optional; input tiles work independently.

Do not overwrite `enabled_accessibility_services` with a one-item list: that can disable unrelated services. Test power, volume holds, Back, Source and Home with the actual remote after enabling it.

## Restore the original Home app

Ensure your original Home component is enabled. Use the component you recorded during setup.

~~~text
adb -s <TV_IP>:<ADB_PORT> shell cmd package set-home-activity --user 0 <ORIGINAL_HOME_COMPONENT>
~~~

Disable **Input Home app buttons** in Accessibility. Confirm the original Home works before uninstalling Input Home. Uninstalling erases its settings.

~~~text
adb -s <TV_IP>:<ADB_PORT> uninstall com.gathin.tvhome
~~~
