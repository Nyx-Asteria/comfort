# Native Kia-style UI implementation

The 2.0.0 Activity is a native API 19 view hierarchy, not a WebView. It keeps the original app/package ID and threshold provider. General, Seat Heating, Seat Ventilation, Steering Wheel, Passenger Settings and Advanced are wired through ComfortEngine snapshots and immutable ComfortConfig; they do not issue direct vehicle commands. Only Run climate check explicitly requests evaluation. Master, notice, seat/wheel policies, F/C thresholds, passenger occupancy, rear hardware, watchdog and interval are preserved. The header is centered below the system-managed status bar. Navigation width is 29%; each pane scrolls.

## Asset boundary

Archived resource APKs were identified in shared research storage, but the connector exposes LFS pointers, not APK contents. Public icon-pack source contains Kia climate and comfort launcher PNGs. The initial public implementation ships original fallback gradients and existing icon files; no proprietary firmware bytes were copied. Resolve exact resource package/name and safe on-unit resource lookup (or authorized redistributable asset) before claiming OEM visual parity. Use the default system font until a supported on-unit Kia font path is verified; do not distribute extracted fonts.

## Emulator acceptance

Use an isolated emulator with a compatible HMG-API 1.1.0 environment and test signing; do not reuse disposable signing keys on the real head unit. At 1920x720 test centered title and OEM status bar reservation, all six pages, landscape scaling, scroll/touch targets, day/night, simulated F/C and missing readings, occupied/empty passenger, unsupported trim, stepper bounds, save/reopen, rapid taps with asynchronous snapshots, watchdog default off/5 minutes and bounds, manual check. Compare against approved prototype. Real BCM/DATC, seat/wheel actuation and simultaneous projection access require actual vehicle validation.

## Plain Android 4.4.2 emulator (API 19)

A native Kia emulator is not required to inspect the Activity. Use a landscape 1920x720 API 19 emulator where possible; standard Android SystemUI and density will differ from Gen5W. After installing a compatible test-signed Comfort APK, launch directly with `adb shell am start -n dev.lemoyne.comfort/.MainActivity`. No Kia launcher dependency is needed for that path. Without HMG-API and cabin services, telemetry is genuinely unavailable and settings persistence/command delivery are not validated. Do not interpret unavailable sensors as off; the UI should remain usable for layout inspection. Installing the full HMG-API stack on stock Android is a separate compatibility task. Never use emulator/test-signed packages on the vehicle.

Native switches are CompoundButton-based and bind without firing user changes; device indicators use original vector icons, three colored seat bars, and a binary wheel icon. Threshold and watchdog steppers disable at limits; rear device and policy rows hide with capabilities. Test against the actual emulator before judging dimensions or graphics. No stock launcher or OEM SystemUI has been emulated in this checkpoint.
