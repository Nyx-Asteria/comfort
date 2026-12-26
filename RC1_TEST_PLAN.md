# Comfort 2.1.0-rc.1 — compatibility-only functional candidate

## Source comparison
Base: fork 2.0.0 b7c6d4e665eba0de5199f527cd43d6c9f051e657, common ancestor 32b5209e628cc533a55ea966996313699f19be6f, upstream main (six commits after ancestor). Upstream changes concentrated in standalone OEM transport, package wrappers, runtime selection/settings, startup-notice handling, loopback changes, and tests. The external OpenLink marker removal was already integrated in the fork. Retain the fork's more complete gasoline/EV session rules, watchdog, initial-recovery, late boarding, manual adjustment tracking, diagnostics consent, threshold provider, and UI. Do not import upstream startup-notice dismisser, root kick command, unauthenticated privileged TCP RPC, or automatic APK uninstall on certificate mismatch.

## Runtime choices
- HMG-API uses the existing SDK 1.1.0, owner permission decisions and CabinDaemon.
- Standalone Nemesis package ID nyx.comfort.gen5w (separate from upstream). No HMG-API dependency or automatic delegation; refuses overlapping framework installation. Separate USB distributions avoid accidental cross-framework updates.
- Nemesis supervises UID-1000 CabinDaemon via mode=restart; daemon in turn supervises ComfortService and QuickBoot using the existing cold-boot projection runway and wake detection. A UID-authenticated Android local socket carries vehicle commands, telemetry and settings; the legacy TCP telemetry endpoint remains HMG-API-only. The vehicle bridge rechecks power/standby before commands. No startup_notice command. No direct CAN or /system changes.
- Watchdog is the same opt-in temperature-triggered logic; not a process watchdog. No Park requirement added for confirmed ignition-on sessions. Unknown ignition retains the existing Park/powered-seat fallback. No change to safety/standby gates or threshold policies. No UX redesign; only report connected runtime in the existing status line.
- Diagnostic capture remains off unless explicit Boolean consent; standalone diagnostics use the same HMG-API log tag (logcat on Nemesis). No automatic export.
- Package ZIP uses descriptor 1.1 and numeric RC 2.0.99.1; APK version 2.1.0-rc.1, code 17. No separate Nemesis wrapper signing requirement is documented: https://github.com/xwtk/hmg_nemesis/wiki/Packages. Reuse owner APK key and HMG-API author key for in-place update. No Store submission or release. The RC Actions build labels disposable-key output as fresh-install-only if the owner credentials are not configured.

## Required parked hardware tests, before UI work
1. Install each test distribution on its own runtime; check signing label and checksum, no coinstallation.
2. Cold boot, QuickBoot, silent charging/dark remote wakes, ignition off, radio off during active ICE session. Confirm no unnecessary actions during dormant wake and no projection regression.
3. Driver heat/vent and wheel heat, passenger occupancy/late boarding, rear equipment detection. Observe BCM/VR results, do not intentionally exercise unconfirmed hardware.
4. Explicitly enable temperature watchdog; short interval, unchanged ambient must not undo a manual adjustment, changed temperature should reconcile eligible targets including off. Disable and confirm no watchdog writes. Host tests simulate temperature changes but do not validate the OEM Binder services.
5. Kill CabinDaemon while stationary, verify Nemesis restarts it; kill ComfortService, verify sticky/daemon recovery. Confirm a single instance and no duplicate commands. Test idle power and wake behavior.
6. Test settings persistence, update/uninstall, certificate mismatch refusal, clean removal and rollback. The staged-backup convention follows upstream and needs real Nemesis validation.
7. Test the authenticated local socket (UID verification, SELinux, package manager compatibility) on the actual firmware; fail closed if unavailable. Verify logcat opt-in/off and exact UID-1000 vehicle access.
8. Only after both runtime candidates pass, proceed with Genesis theme and existing layout fixes in RC2.

This is experimental, not a release or a hardware-verified build. No firmware patches or automatic migration/uninstall are intended.
