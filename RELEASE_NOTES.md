# Comfort 2.0.0

A major HMG-API-only update focused on native Gen5W presentation and dependable cabin comfort automation.

## Climate automation

- Gasoline ignition-powered sessions, including driving outside Park; retain EV Ready and supported charging/Utility sessions.
- Occupancy-aware front passenger comfort, including late boarding. Unknown occupancy defers commands when detection is enabled.
- Conservative initial application, fresh command preflight, preservation of observed manual adjustments, and bounded initial recovery (15-second intervals, up to five additional rounds within 120 seconds).
- Optional temperature watchdog, OFF by default, five-minute default interval adjustable from 1–10 minutes. Changed temperature reconciles exact enabled targets, including heat/vent transitions and OFF. Unchanged temperature skips. Startup and boarding remain conservative.
- Three-level front heat and ventilation, binary steering-wheel heat, configurable passenger/rear policies and trim-aware capability detection. Unit-aware thresholds in Fahrenheit and Celsius.
- Remove external OpenLink standby marker dependency and obsolete startup-dismissal behavior; retain dedicated cabin telemetry daemon and cold-boot runway. Preserve optional projection threshold provider v1.

## Interface

- Six native-style pages with sidebar, centered header, consistent controls, adaptive seat indicators, seven-band temperature spectrum and distinct unknown states.
- Three persistent themes: Kia (default), Hyundai Light and Hyundai Dark, with blue accents for Hyundai. Reusable AppTheme palette and KiaUi adapter. Stable profile-compatible appearance IDs; no global cross-app synchronization.
- Simplified Advanced: appearance, watchdog and interval only.
- Owner-approved transparent three-blade fan icon: 99×99 source and stock HMG-API day/night/disabled launcher variants, plus APK icon.

## Diagnostics and distribution

- Strict opt-in diagnostics, OFF by default. Missing or invalid consent fails closed. Bounded message size and duplicate suppression. View Comfort messages in HMG-API Logs → Mods; explicit USB report through Record a problem. No separate journal/export or external-storage permission. HMG-API owns retention and report scope.
- Stable HMG-API 1.1.0 SDK pinned by SHA-256; declared runtime floor >=1.0.0. Applicable upstream changes through 1.2.0, excluding standalone Nemesis functionality. No standalone Nemesis packages.
- API 19, version 2.0.0, Android versionCode 16; app/mod/provider identities retained. Expected owner-key-signed distribution: hmgapi-comfort-v2.0.0.zip, hmgapi-comfort-v2.0.0-hmgapi-usb.zip and SHA256SUMS.
- Separate disposable emulator APK with shared UI, policy and settings codec, simulated DL322 gasoline vehicle, optional rear equipment and ADB controls. Never install emulator APK on the head unit.

## Installation

Use HMG-API 1.1.0 for initial validation. Back up settings before migrating from a different signing identity. Extract the USB archive to a FAT32/exFAT drive, retaining HMGAPI/updates/hmgapi-comfort-v2.0.0.zip. Install via HMG-API Updates, apply changes and authorize the appropriate seat heat, ventilation and wheel heat commands. Do not run competing automatic climate mods. Watchdog and diagnostics default OFF.

## Validation and limitations

Development icon checkpoint 6f6d38c passed CI 46831143074. The manually dispatched Release workflow runs CI and permanent signing on its exact source revision before publication. Owner emulator screenshots confirm Kia rear-seat layout and Hyundai Dark appearance. Host policy and packaging tests are not physical hardware validation. Primary target is 2022 US Kia K5 EX DL322 (260507); actual 2.0.0 vehicle validation remains pending. Historical upstream Ioniq 5 testing is not a new compatibility claim. Hyundai palette approximations and deferred OEM typography/background remain known limitations. Genesis appearance is reserved for a later version.

See [release validation](docs/release-validation.md) and [emulator instructions](docs/emulator.md). Upstream author attribution and AGPL-3.0 retained.
