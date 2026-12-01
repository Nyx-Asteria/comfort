# Native Kia-style UI implementation

The 2.0.0 Activity is a native API 19 view hierarchy, not a WebView. It keeps the original app/package ID and threshold provider. General, Seat Heating, Seat Ventilation, Steering Wheel, Passenger Settings and Advanced are wired through ComfortEngine snapshots and immutable ComfortConfig; they do not issue direct vehicle commands. Only Run climate check explicitly requests evaluation. Master, notice, seat/wheel policies, F/C thresholds, passenger occupancy, rear hardware, watchdog and interval are preserved. The header is centered below the system-managed status bar. Navigation width is 29%; each pane scrolls.

## Asset boundary

Archived resource APKs were identified in shared research storage, but the connector exposes LFS pointers, not APK contents. Public icon-pack source contains Kia climate and comfort launcher PNGs. The initial public implementation ships original fallback gradients and existing icon files; no proprietary firmware bytes were copied. Resolve exact resource package/name and safe on-unit resource lookup (or authorized redistributable asset) before claiming OEM visual parity. Use the default system font until a supported on-unit Kia font path is verified; do not distribute extracted fonts.

## Emulator acceptance

Use an isolated emulator with a compatible HMG-API 1.1.0 environment and test signing; do not reuse disposable signing keys on the real head unit. At 1920x720 test centered title and OEM status bar reservation, all six pages, landscape scaling, scroll/touch targets, day/night, simulated F/C and missing readings, occupied/empty passenger, unsupported trim, stepper bounds, save/reopen, rapid taps with asynchronous snapshots, watchdog default off/5 minutes and bounds, manual check. Compare against approved prototype. Real BCM/DATC, seat/wheel actuation and simultaneous projection access require actual vehicle validation.

## Plain Android 4.4.2 emulator (API 19)

A native Kia emulator is not required to inspect the Activity. Use a landscape 1920x720 API 19 emulator where possible; standard Android SystemUI and density will differ from Gen5W. After installing a compatible test-signed Comfort APK, launch directly with `adb shell am start -n dev.lemoyne.comfort/.MainActivity`. No Kia launcher dependency is needed for that path. Without HMG-API and cabin services, telemetry is genuinely unavailable and settings persistence/command delivery are not validated. Do not interpret unavailable sensors as off; the UI should remain usable for layout inspection. Installing the full HMG-API stack on stock Android is a separate compatibility task. Never use emulator/test-signed packages on the vehicle.

Native switches are CompoundButton-based and bind without firing user changes; device indicators use original vector icons, three colored seat bars, and a binary wheel icon. Threshold and watchdog steppers disable at limits; rear device and policy rows hide with capabilities. Test against the actual emulator before judging dimensions or graphics. No stock launcher or OEM SystemUI has been emulated in this checkpoint.

## Test artifact and watchdog status

The reusable SDK CI uploads `mod-test-packages` for 14 days. On a green run for branch 2.0.0, download that artifact, open the inner HMG-API mod ZIP and extract the built Comfort.apk (locate it by filename). Use `adb install Comfort.apk` on the isolated API19 emulator, then the direct Activity launch above. CI signatures are disposable; uninstall the old emulator test APK before installing another if signatures differ (this loses app-local data). No production key or release is required. A plain Android emulator without HMG-API can check visual navigation but not authoritative persistence or real climate commands.

Advanced shows scheduler status, age of last scheduled check, and result. Initial baseline is not counted as a scheduled check; invalid or unchanged temperatures are reported distinctly. Countdown is indicative from the last existing engine snapshot, not an extra timer. “Command round resolved” means the cooperative retry logic completed (including already active/preserved targets), not a claim of actual hardware actuation. No additional polling introduced.

For a fully standalone visual and interactive build, use the dedicated [Comfort Emulator](emulator.md) artifact instead of the production mod APK. It shares the production Activity, widgets, resources, config codec and policy; the separate backend and explicit test receiver are not included in production.

## Visual refinement after first emulator screenshot

Owner prefers original demo layout/iconography and requests removal of header Back button. Shared Activity now uses 32-unit centered header, icon sidebar with selected accent stripe, compact two-column temperature/spectrum and borderless device indicators, horizontal seat stages and binary wheel indicator, flat red/peach/neutral/blue threshold spectrum, compact settings and inline climate-check footer. No separate emulator layouts. Passenger occupancy remains on Passenger Settings and indicator accessibility description. Earlier screenshot used unknown equipment (rear rows shown); dedicated DL322 simulator fixes rear hardware absent. Geometry and appearance still need actual emulator review. OEM assets remain unresolved.

## Fixed spectrum geometry

The approved seven-band spectrum has three equal warm bands, one neutral band, and three equal blue bands. On ventilation-equipped vehicles the palette and boundaries remain fixed even if thresholds or automation toggles change. Six live threshold values are shown at their fixed boundaries in the current vehicle unit; labels and ambient marker are the only changing temperature elements. The marker uses a piecewise-linear scale between configured thresholds, with clamped exterior endpoints (nominal -5..115°F / -20..46°C, extended beyond outlying thresholds). Equal thresholds retain their visual bands and use highest-level policy precedence at equality; zero-span intermediate stages may be skipped by the marker. On heat-only hardware the unavailable blue bands are neutral and their labels omitted, but the heating boundaries remain fixed. The extra label row increases spectrum height from 29 to 39 layout units. No climate policy or settings changes. Emulator and production share the same implementation.

## Approved adaptive General overview (2026-12-01)

Owner approved all six page layouts and the interactive adaptive prototype. The 42/58 weather/indicator split remains; front indicators stay in one row, rear indicators occupy a centered second row within the indicator column (one equipped rear seat centers independently). Weather reading grows from 30 to 55 layout units and height from 34 to 59 only when rear equipment is present, lowering the spectrum; unavailable reading uses the compact font to avoid clipping. Keep seat/wheel names, icon colors and level bars; remove redundant visible Off/On/Heating/Ventilation labels on General only. Spoken descriptions retain full state and occupancy; hollow gray bars distinguish unknown from dim solid off. No other page, policy, or spectrum geometry changes. Actual rendering requires next emulator review.

OEM background investigation: private firmware inventory includes hkmc-res.apk, GeneralSettings.apk, Settings_W.apk, ThemeSettings.apk and Launcher_WP3.apk as Git LFS pointers, not inspectable APK bytes via available connector. Need owner-side asset/resource inventory or actual authorized local APK bytes. Do not invent OEM resource names or bundle firmware/font bytes. Prefer runtime lookup of verified installed resource with safe fallback; emulator can use owner-supplied reference locally. Current gradient remains until verified.
