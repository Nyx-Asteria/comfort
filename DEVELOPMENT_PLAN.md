# Comfort 2.0.0 development specification

Target: 2.0.0 on branch 2.0.0; baseline fork 1.2.0 (cd1edc5474847032660fa406f90c55adc30dc0f8). Android API 19, Gen5W 1920x720; gasoline Kia K5 is primary vehicle, retain other verified hardware profiles where practical. No release or owner signing until separately approved.

## Release versioning
Owner directive (2026-12-01): no release-candidate suffixes for Comfort. First public release is 2.0.0; subsequent fixes increment the patch number (2.0.1, 2.0.2, etc.). Internal development checkpoints use commit SHAs and CI run IDs, not RC versions. Publish ordinary full GitHub releases with complete changelogs and testing guides after approval; do not mark releases as prereleases. Keep manifest/APK version and release metadata synchronized; advance Android versionCode monotonically. No change to upstream dependency version names or historical releases.

## Approved interface
Recreate the approved functional prototype in native Java views, no WebView or Material Design dependency. OEM-managed status bar remains untouched; center Comfort in a separate title row beneath it. Use genuine Kia background and climate launcher icon from authorized local/OEM sources; do not redistribute proprietary firmware/assets without authorization. Existing UI concept: roughly 30% sidebar, subtle selected row highlight, thin separators, square temperature steppers, day/night theme, touch-friendly rows, independently scrollable content. Match factory insets; don't draw a second clock or navigation bar.

Pages:
- General: ambient temperature, heating/neutral/ventilation spectrum, live driver/passenger/wheel indicators, automation master switch, activation notification, climate check.
- Seat Heating: three independent ordered thresholds, defaults 25/38/50 F, reset; master switch governs heating.
- Seat Ventilation: enable switch, three ordered thresholds, defaults 95/85/75 F (high/medium/low), reset; hide if unsupported.
- Steering Wheel: enable automatic wheel heating, one independent activation threshold (45 F), reset and live status. **Wheel is strictly binary on/off; no level selector, multi-stage bars or L1/L2/L3 display.** Unknown telemetry is shown separately, never treated as confirmed off.
- Passenger Settings: off / one step lower / match, occupancy requirement, late boarding; show separate rear heat policies only where detected; rear seats may have two levels.
- Advanced: climate recovery watchdog, proposed interval 30 s and recovery window 120 s, diagnostics and useful status; validate timing before finalizing.
Follow the vehicle temperature unit, preserve independent whole-degree C/F settings and existing debounced config persistence. Maintain optional projection threshold provider authority, six IDs, version 1, and unit guard. UI must call ComfortEngine/ComfortConfig, not BCM directly.

## Engineering stages and gates
1. Baseline: preserve original IDs, author attribution, AGPL, local threshold bridge and signing migration. Enable 2.0.0 CI; use official HMG-API 1.1.0 release SDK with upstream checksum and matching CI workflow. Keep owner signing restricted to the historical branch until a new build is approved. Leave runtime version at 1.2.0 during initial development; synchronize APK/mod metadata at release packaging. No wholesale upstream 1.2.0 merge: exclude standalone Nemesis bridge/runtime, installer dependencies and direct vehicle command fallback. Audit remaining shared changes individually.
2. Backend audit: gasoline ignition vs EV readiness, stale/unknown telemetry, seat capability and occupancy, temperature sentinels, settings persistence and wake/sleep. Verify BCM/USM mapping and binary wheel. Avoid waking parked head units or issuing commands when active session is unverified.
3. Coexistence: explicit user commands (physical or projection) take precedence. Observe and test command/readback races, Binder listener lifetimes, cached telemetry and manual off/level changes; no companion changes without coordination.
4. Watchdog: per-device initial action status and bounded recovery only for unresolved actions; reuse current worker/telemetry; no periodic full climate checks. Cancel on power loss, invalid state, permission refusal or manual changes; do not reapply confirmed devices or restart a completed session blindly after process death. Unknown occupancy should fail closed when occupancy gating enabled. Ensure no concurrent sequences and avoid IPC contention. Measure before selecting final intervals. Distinguish deliberate manual climate checks from automated recovery.
5. Startup removal: retain privileged cabin telemetry, wake lifecycle and service supervisor; remove all startup dismissal commands, permission, UI/config, retry and tests; rename daemon as appropriate; no hidden fallback. Retain supported HMG-API command authorization.
6. UI implementation: approved native design above; use local asset discovery and lawful fallback, verify API19 and insets. Hardware tests separately from host tests.
7. Logging: bounded useful diagnostics, persistent session evidence, USB export without sensitive data; no unnecessary polling or duplicate logs.
8. Final regression: host policy tests, package contract, settings migration, install/update/uninstall, lifecycle, companion coexistence, release metadata and permanent signing. Vehicle validation is separately tracked, not development progress. Publish only on explicit approval.

## Checkpoint discipline
Meaningful commits; no knowingly broken checkpoints. Each source commit updates HANDOFF.md (public-safe) and mirrors detailed provenance separately in the private archive. Verify CI at exact commit before advancing; no cross-repo runtime changes. Preserve main, 1.2 and historical branches.
