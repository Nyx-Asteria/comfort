# Comfort 2.0.0 validation checklist

Record exact SHA, CI run, vehicle/firmware, HMG-API version and results. Host CI and emulator are not physical vehicle certification.

## Before signing
- All pin, mod/package and emulator jobs pass on consolidated SHA.
- Approved temporary icon integrated or explicitly waived; OEM background/font deferred.
- Version 2.0.0, versionCode 16, app and mod IDs unchanged.
- No standalone transport, startup dismissal, external standby marker or emulator receiver.
- Settings upgrade preserves thresholds, units, policies; missing diagnostics/watchdog false; provider unchanged.

## Emulator
- Six pages, Advanced scrolling, day/night, spectrum, units, rear equipment variants and unknown states.
- Initial startup, late boarding, manual preservation, changed/unchanged watchdog temperatures, transitions/off; disabled watchdog independence.
- Settings persistence, logging default OFF; export unavailable in emulator.

## Parked vehicle
- Authorization, gasoline/EV startup, cold-boot runway, QuickBoot, ACC, remote climate and radio-off. No commands in inactive/unverified sessions.
- Driver/passenger heat/vent levels and transitions, manual holds, binary wheel, rear options and occupancy; boarding and watchdog coexistence.
- Projection threshold provider read/adjust, unit guard, independent mod disablement and settings reload.
- Missing/invalid consent: no diagnostic events/files/export; opt-in journal bounded/rotating, restart retention, opt-out stops recording.
- Create top-level ComfortLogs USB folder; manual export with capture on/off and old records; no automatic export; no unrelated logs; unplug during export; no successful incomplete copy. Verify permissions and mount visibility.
- Install/update/remove with approved signer and explicit migration backup.

## Publication
Owner approves exact signed artifact and full changelog/test guide; ordinary full release, no draft/prerelease or RC suffix. Distinguish passed vehicle tests from pending.
