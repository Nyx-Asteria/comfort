# Comfort 2.0.0 validation checklist

Record exact SHA, CI run, vehicle/firmware, HMG-API version and results. Host CI and emulator are not physical vehicle certification.

## Before signing
- All pin, mod/package and emulator jobs pass on consolidated SHA.
- Approved three-blade launcher artwork integrated; check all four 99×99 variants and APK icon. OEM background/font deferred.
- Version 2.0.0, versionCode 16, app and mod IDs unchanged.
- No standalone transport, startup dismissal, external standby marker or emulator receiver.
- Settings upgrade preserves thresholds, units, policies; missing diagnostics/watchdog false; provider unchanged.

## Emulator
- Six pages, Advanced scrolling, day/night, spectrum, units, rear equipment variants and unknown states.
- Initial startup, late boarding, manual preservation, changed/unchanged watchdog temperatures, transitions/off; disabled watchdog independence.
- Settings persistence; Advanced contains only theme, watchdog toggle and interval. No diagnostic UI or reset button.

## Parked vehicle
- Authorization, gasoline/EV startup, cold-boot runway, QuickBoot, ACC, remote climate and radio-off. No commands in inactive/unverified sessions.
- Driver/passenger heat/vent levels and transitions, manual holds, binary wheel, rear options and occupancy; boarding and watchdog coexistence.
- Projection threshold provider read/adjust, unit guard, independent mod disablement and settings reload.
- HMG-API Comfort settings: missing/invalid consent produces no Comfort diagnostics; explicit enable produces prefixed messages in Logs > Mods; disable stops new events. Verify app and cabin daemon, restart behavior, deduplication and HMG-API Record a problem USB report. No separate Comfort export or storage permission. HMG-API owns retention and report contents.
- Install/update/remove with approved signer and explicit migration backup.

## Publication
Owner approves exact signed artifact and full changelog/test guide; ordinary full release, no draft/prerelease or RC suffix. Distinguish passed vehicle tests from pending.

## First parked K5 test

1. Record firmware, HMG-API and signed build identity. Confirm command permissions, correct hardware capabilities, ambient reading and no rear seat indicators on DL322 EX. Start with watchdog and logging OFF.
2. Verify initial cold-weather levels and wheel threshold against native controls. Observe manual level changes and confirm initial recovery preserves them. With passenger Match and occupancy detection enabled, verify late boarding and no commands for empty/unknown occupancy.
3. Check native heat/vent states and transitions at available ambient temperatures. Use emulator for unavailable seasonal conditions rather than spoofing vehicle sensors.
4. Enable a one-minute watchdog for supervised testing; confirm unchanged temperature skips and changed temperature reconciles exact eligible targets. Restore desired interval or disable.
5. Test parked ignition OFF, ACC, QuickBoot, radio-off and remote climate separately. Verify inactive/unauthorized command suppression and preservation of active remote climate. Check projection threshold interoperability with compatible CPUL separately.
6. Explicitly enable Comfort diagnostics in HMG-API and verify app/daemon messages, then Record a problem to USB, review report, disable logging and verify new Comfort records stop.
7. Verify theme persistence after reopening and rebooting, launcher icon and settings retention. Record PASS/FAIL/UNTESTED for actual observations.
