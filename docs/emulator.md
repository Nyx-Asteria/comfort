# Comfort Emulator — Android 4.4.2 (API 19), Windows CMD

**Emulator only.** Download the separate `Comfort-Emulator-<commit SHA>` artifact from the CI run on branch 2.0.0. Extract `Comfort-Emulator.apk`. This is not a mod ZIP, uses a separate application ID `dev.lemoyne.comfort.emulator`, and has a disposable emulator certificate. Do not install on the vehicle. The production app and mod are unchanged in identity.

```cmd
adb devices
adb install -r Comfort-Emulator.apk
adb shell am start -n dev.lemoyne.comfort.emulator/dev.lemoyne.comfort.MainActivity
```

If a later CI artifact has a different test signature, uninstall the emulator app first (this clears emulator settings):
```cmd
adb uninstall dev.lemoyne.comfort.emulator
adb install Comfort-Emulator.apk
```

Comfort Emulator also appears in the normal Android launcher. Your 1920×720, 240 dpi, x86 KitKat setup is the target. The APK has Java-only code and shared production resources, uses the same MainActivity/layout/widgets, and forces both theme implementations dark. No HMG-API install, authentication, OEM services, real cabin daemon or connection required. “Connected” is a simulated flag. Settings are stored synchronously in the emulator app's private SharedPreferences using the production configuration codec. Telemetry is in memory and resets when the process dies. Default: K5 EX DL322 gasoline, front heat/vent, wheel heat, no rear seat heat, 60°F, front seats off, wheel off, passenger empty, ignition on, Park, connected, Fahrenheit. OEM background/font remain the same production fallback pending integration.

## Broadcast reference

Each command is one line, compatible with Windows CMD. No root required. All SET fields use `--es` strings; multiple fields may be supplied in one broadcast. Values are case-insensitive. The receiver validates the entire patch before committing it. Invalid fields/values report ERROR and leave all signals unchanged.

| Field | Values |
|---|---|
| driver | off, heat1, heat2, heat3, vent1, vent2, vent3, unknown |
| passenger | same, independent of driver |
| wheel | off, on, unknown |
| temp_f | decimal °F, or unknown |
| temp_c | decimal °C, or unknown; mutually exclusive with temp_f |
| occupancy | empty, occupied, unknown |
| ignition | off, acc, on, unknown |
| gear | park, reverse, neutral, drive, unknown |
| connected | true, false |
| units | F, C (display units, independent of temperature input unit) |

Temperature range/sentinel validation is the existing production policy: F -58..158, C -50..70, -40 rejected. Rear hardware and EV-ready are fixed to the K5 EX profile; non-Park gears map to gear.park=0.

```cmd
adb shell am broadcast -n dev.lemoyne.comfort.emulator/dev.lemoyne.comfort.EmulatorReceiver -a dev.lemoyne.comfort.emulator.SET --es driver heat3
adb shell am broadcast -n dev.lemoyne.comfort.emulator/dev.lemoyne.comfort.EmulatorReceiver -a dev.lemoyne.comfort.emulator.SET --es passenger vent2
adb shell am broadcast -n dev.lemoyne.comfort.emulator/dev.lemoyne.comfort.EmulatorReceiver -a dev.lemoyne.comfort.emulator.SET --es wheel on
adb shell am broadcast -n dev.lemoyne.comfort.emulator/dev.lemoyne.comfort.EmulatorReceiver -a dev.lemoyne.comfort.emulator.SET --es temp_f 28.5
adb shell am broadcast -n dev.lemoyne.comfort.emulator/dev.lemoyne.comfort.EmulatorReceiver -a dev.lemoyne.comfort.emulator.SET --es temp_c 10 --es units C
adb shell am broadcast -n dev.lemoyne.comfort.emulator/dev.lemoyne.comfort.EmulatorReceiver -a dev.lemoyne.comfort.emulator.SET --es occupancy occupied
adb shell am broadcast -n dev.lemoyne.comfort.emulator/dev.lemoyne.comfort.EmulatorReceiver -a dev.lemoyne.comfort.emulator.SET --es ignition on --es gear drive
adb shell am broadcast -n dev.lemoyne.comfort.emulator/dev.lemoyne.comfort.EmulatorReceiver -a dev.lemoyne.comfort.emulator.SET --es connected false
adb shell am broadcast -n dev.lemoyne.comfort.emulator/dev.lemoyne.comfort.EmulatorReceiver -a dev.lemoyne.comfort.emulator.SET --es connected true --es units F
adb shell am broadcast -n dev.lemoyne.comfort.emulator/dev.lemoyne.comfort.EmulatorReceiver -a dev.lemoyne.comfort.emulator.SET --es driver heat3 --es passenger vent2 --es wheel on --es occupancy occupied --es temp_f 28 --es ignition on --es gear park
adb shell am broadcast -n dev.lemoyne.comfort.emulator/dev.lemoyne.comfort.EmulatorReceiver -a dev.lemoyne.comfort.emulator.SET --es driver unknown --es passenger unknown --es wheel unknown --es occupancy unknown --es temp_f unknown
```

Other actions (same explicit receiver):
```cmd
adb shell am broadcast -n dev.lemoyne.comfort.emulator/dev.lemoyne.comfort.EmulatorReceiver -a dev.lemoyne.comfort.emulator.QUERY
adb shell am broadcast -n dev.lemoyne.comfort.emulator/dev.lemoyne.comfort.EmulatorReceiver -a dev.lemoyne.comfort.emulator.CHECK
adb shell am broadcast -n dev.lemoyne.comfort.emulator/dev.lemoyne.comfort.EmulatorReceiver -a dev.lemoyne.comfort.emulator.ADVANCE --ei minutes 5
adb shell am broadcast -n dev.lemoyne.comfort.emulator/dev.lemoyne.comfort.EmulatorReceiver -a dev.lemoyne.comfort.emulator.RESET
adb shell am broadcast -n dev.lemoyne.comfort.emulator/dev.lemoyne.comfort.EmulatorReceiver -a dev.lemoyne.comfort.emulator.RESET_SETTINGS
adb logcat -s ComfortEmulator
```

QUERY returns telemetry and current settings; CHECK invokes the same simulated manual climate evaluation as the UI; ADVANCE advances the emulator-only monotonic clock 1–60 minutes and runs a tick (one due check, not a replay of every missed check); RESET restores default simulated telemetry without clearing settings; RESET_SETTINGS restores only Comfort settings. The receiver is explicit and exported only in this APK. Success is result=-1 and data contains state; error is result=0 with explanation. For exact screenshots, disable Automatic climate or disable the watchdog and passenger automation as needed: when the Activity is visible the emulator runs a one-second tick that uses shared policy for initial activation, late boarding, watchdog and observed manual holds. SET injects signals immediately; subsequent eligible automatic checks may change off devices. No recovery retry/Binder delay, actual power management, authentication, transport, or OEM service behavior is modeled. No activity is started from the receiver. Reopening after process death restores settings but initializes fresh telemetry. Test screenshots via:

```cmd
adb shell screencap -p /sdcard/comfort.png
adb pull /sdcard/comfort.png
```
