<p align="center"><img src="artwork/tile.png" alt="Comfort" width="600"></p>

Automatic seat and steering wheel heating, and seat ventilation. Features themes inspired by Kia and Hyundai and a shared API for other packages.

A native Kia-style cabin comfort automation mod for **Hyundai, Kia, and Genesis Gen5W** widescreen head units running **[HMG-API](https://github.com/Open-HMG/HMG-API)** (`>= 1.0.0`).

Automatically warms seats across three winter temperature tiers and switches the steering wheel heater on at its independent threshold, ventilates front seats across three summer cooling tiers, and gives you a native two-pane Kia-style dashboard right on your car's `1920×720` display.

> **2.1.0-rc.3 functional test branch:** adds an experimental standalone Nemesis distribution alongside HMG-API. RC2 installed, launched, and reported live telemetry and initial climate operation on the owner’s 2022 K5 Gen5W_M. RC3 spacing/theme and watchdog adjustment verification remain pending. See [RC3 test notes](RC3_TEST_PLAN.md). Stable 2.0.0 remains HMG-API-only.

---

## Nyx fork — 2.1.0-rc.3

Based on upstream Comfort 1.1.11, with relevant HMG-API-only changes from upstream 1.2.0 (stable SDK and vehicle-driven standby). Adds the optional version-1 projection threshold provider for compatible Nyx CarPlay Ultra builds; Comfort retains validation, persistence and automation. Full vehicle validation is not claimed. Upstream attribution and AGPL-3.0 license retained.

## Features

- **3-Tier Cold-Weather Seat Heating & Binary Steering Wheel Heating**
  - Automatic **Metric (`°C`) & Imperial (`°F`) Vehicle Unit Support**: detects your car's active temperature unit setting (`°C` or `°F`) automatically, displays live outside temperature and seasonal spectrum ranges in your preferred unit, and steps thresholds in whole `1 °C` or `1 °F` increments (defaults: `≤ -4 °C` / `25 °F` → L3, `≤ 3 °C` / `38 °F` → L2, `≤ 10 °C` / `50 °F` → L1, plus independent **Steering Wheel Heat** at `≤ 7 °C` / `45 °F`).
  - Activates on confirmed **gasoline ignition / EV Ready** drive starts and during **plugged-in / charging / Utility Mode** cabin sessions when you enter **Ignition ON** (`Start` without brake while tethered, shown as `Charge · ON`)—while distinguishing unpowered **ACC** standby (`Charge · ACC`) and designed to stay silent during unoccupied overnight charging or dark-screen remote Bluelink wakes (vehicle verification pending).
  - Includes a dedicated UID-1000 `DATC` / `BCM` Binder push bridge so live outside temperature (`°C` and `°F`) and steering wheel heat recover immediately on QuickBoot wakes while plugged in and charging, ignores raw `-40` pre-CAN wake sentinels, verifies seat/wheel state closed-loop against BCM/VR, and conservatively preserves observed active modes and adjustments.
- **3-Tier Warm-Weather Front Seat Ventilation**
  - Automatic summer seat cooling thresholds (`1 °C` or `1 °F` increments) for **Level 3**, **Level 2**, and **Level 1** front ventilation (defaults: `≥ 35 °C` / `95 °F` → L3, `≥ 29 °C` / `85 °F` → L2, `≥ 24 °C` / `75 °F` → L1) on vehicles equipped with ventilated seats—automatically hidden on trims without ventilated seats.
- **Automatic Front-Passenger Occupancy Detection, Trim-Aware Hardware Detection & Rear Seat Policies**
  - **Automatic Trim Capability Detection**: reads live Gen5W `BCM` / `USM` seat option codes (`*SeatHeatOption`) and silently hides ventilated front-seat or heated rear-seat tiles, toggles, policies, and summer threshold cards when not equipped on the vehicle.
  - **Front Passenger Policy** (`Off`, `-1 Step` gentler than driver, or `Match` driver) for both heating and cooling.
  - **Only When Passenger Detected** *(enabled by default)*: reads live Gen5W seat-occupancy classification & buckle sensors (`HSCAN.getOccupancy`, `SYS.getClassStatus`, `HSCAN.getAsstStBltSwSta`) so solo drives never heat or cool an empty passenger seat—and **automatically turns on passenger comfort mid-session** if a passenger sits down or buckles up after startup.
  - **Rear Heated Seats Policy** (`Off`, `-1 Step`, or `Match` up to 2 rear levels) on vehicles equipped with rear seat heaters.
- **Optional Temperature Watchdog** — off by default; checks every 5 minutes (1–10 adjustable). Skips unchanged temperature by default; changed temperature evaluates exact target levels, modes and off. The separate opt-in Override manual changes setting also evaluates when temperature is unchanged, at the configured interval, not continuously. Initial startup, late boarding and bounded initial recovery remain independent.
- **Opt-in diagnostics** — off by default. Comfort messages go to HMG-API Logs; export through its explicit problem-report workflow.
- **Native-style interface** — six native Android pages, centered title, sidebar, live seat/wheel state, unit-aware threshold controls, and a simplified Advanced page with watchdog and four persistent application themes (Kia, Hyundai Light, Hyundai Dark, Genesis). OEM SystemUI retains status-bar ownership. OEM background and typography are deferred. Launcher artwork uses an approved three-blade fan glyph with stock HMG-API day/night and disabled variants. Existing app identity and settings provider remain unchanged.

---

## Requirements

- A **Hyundai, Kia, or Genesis** vehicle with a **Gen5W** navigation head unit.
- **[HMG-API](https://github.com/Open-HMG/HMG-API)** `1.0.0` or newer installed ([Installing HMG-API](https://github.com/Open-HMG/HMG-API/wiki/Installing-HMG-API)).
- HMG-API 1.1.0 is the pinned build/test SDK; declared runtime floor remains 1.0.0. Standalone Nemesis 1.16+ / 1.17.x is an experimental alternative, not an additional requirement. Do not install both Comfort distributions.

---

## SPARK support

Comfort supports [SPARK (Software Package Administration & Repository Kit)](https://github.com/Nyx-Asteria/HMG-API-Utilities). Add `https://github.com/Nyx-Asteria/comfort` in SPARK’s Repositories page, or download the root [Spark-Manifest.json](Spark-Manifest.json) and import it using Import file. The manifest supplies package identity, artwork and release asset mappings. SPARK is optional; manual installation remains supported.

## Installation

RC3 Actions artifacts only; check SIGNING.txt before installing. The HMG-API transport requires HMG-API first:

| Release asset | Use |
|---|---|
| `hmgapi-comfort-v2.1.0-rc.3.zip` | Signed HMG-API mod |
| `hmgapi-comfort-v2.1.0-rc.3-hmgapi-usb.zip` | Extract to FAT32/exFAT USB for HMG-API Updates |

1. Extract the USB archive so the drive contains `HMGAPI/updates/hmgapi-comfort-v2.1.0-rc.3.zip`.
2. Insert the drive, open HMG-API → Updates, install Comfort and apply changes.
3. For migration from a different signing identity, back up settings before explicit removal; see [signing handoff](SIGNING_HANDOFF.md).
4. Do not run competing automatic seat-heating packages concurrently.

For standalone Nemesis, extract `hmgapi-comfort-v2.1.0-rc.3-nemesis-usb.zip` to the root of a clean USB drive, with `NEMESIS.data` and `packages/`. Install via Nemesis Manager while parked, after Android is booted. The raw `-nemesis-package.zip` is the corresponding local package (no Store approval required). The package refuses HMG-API coexistence and rejects a pre-existing Comfort APK before native installation. RC2 owners may attempt a native update of the same package ID; native Nemesis removes the previous registered APK as part of its update. Settings preservation is covered by host tests, but not yet hardware verified. Back up settings first. If a different Comfort package remains, remove it explicitly. See [RC2 installer fix](RC2_INSTALLATION_FIX.md). Do not overwrite another Comfort installation with a disposable-key artifact.

---

## Required First-Run Permissions in HMG-API

HMG-API protects vehicle climate commands behind owner switches. After installing **Comfort**, open the **HMG-API** app → **Settings / Permissions** once and turn on:

1. **Seat heat** (`seat_heat` for **Comfort**)
2. **Seat ventilation** (`seat_vent` for **Comfort**, if your car has ventilated seats)
3. **Steering wheel heat** (`wheel_heat` for **Comfort**, if your car has a heated wheel)

Then open **Comfort** from the head unit's **All Apps** screen (or bind **Comfort** to your steering-wheel/dash **★** button) and tap **Run Climate Check** to test immediately.

---

## Diagnostics

Logging is off by default. In HMG-API's Mods tab, open Comfort settings and enable Diagnostic logging only when troubleshooting. Apply changes if needed. View messages under HMG-API Logs → Mods. For USB export, insert a USB drive, use Logs → Record a problem, reproduce the issue and stop recording; HMG-API writes a report to its own reports folder. Review the report before sharing it, since it can contain other allowed system/mod diagnostics. Turn Comfort logging off afterward. No separate Comfort journal, storage permission, or USB folder. Physical integration remains unverified. In standalone RC2, no diagnostics toggle has been added to the UI; opt-in is via the explicitly controlled standalone settings file and output is logcat under the existing HMG-API tag. Leave it off except during testing.

---

## Compatibility

Comfort uses HMG-API's cross-vehicle `vehicle` service (`outside_temp`, `outside_temp_f`, `hv.ready`, `gear.park`, `charging`, `seat_heat.*`, `seat_vent.*`, `seat_state.*`, `wheel_heat`) and requires **no per-firmware bytecode hooks**.

| Vehicle | Firmware Tested | HMG-API |
|---|---|---|
| Hyundai Ioniq 5 (`NEEV`, `NEEV23`, `NEEV23SE`, US) | `260507`, `260903` | `1.1.0-rc.3+` |

The Ioniq 5 row records historical upstream validation, not a 2.0.0 vehicle result. Primary fork target: 2022 US Kia K5 EX (DL322, 260507); 2.0.0 physical validation pending.

Tried it on another Hyundai, Kia, or Genesis Gen5W vehicle? Open a [Car Compatibility Report](../../issues/new?template=car-report.yml) to add your model to the table!

---

## Building from Source

```sh
./build.sh
```

`build.sh` automatically downloads and SHA-256-verifies the official **[Open-HMG/HMG-API](https://github.com/Open-HMG/HMG-API)** Mod SDK pinned in [`hmgapi-sdk.json`](hmgapi-sdk.json), compiles `Comfort.apk` targeting Android 4.4.2 (`API 19`), runs all host policy unit tests (`hmgapi-comfort/tools/unit/test.sh`), package tests (`hmgapi-comfort/test.sh`), and head-unit `mksh` script checks (`check-scripts.sh`), and writes signed HMG-API packages into `dist/`.

Historical upstream signer: `28ad71e0-07c0-8e61-8bf3-380cc71f9280` (`lemoyneiv`). This fork uses a separate owner-approved NCPU signing identity; see [SIGNING_HANDOFF.md](SIGNING_HANDOFF.md). Disposable CI artifacts are not releases.

---

## License & Disclaimer

Licensed under **[GNU AGPL-3.0](LICENSE)**. Built on **[Open-HMG/HMG-API](https://github.com/Open-HMG/HMG-API)**.

Not affiliated with or endorsed by Hyundai, Kia, or Genesis. Modifying your vehicle's infotainment head unit is at your own risk.

## Release notes and validation

See [2.0.0 release notes](RELEASE_NOTES.md), [vehicle test guide](docs/release-validation.md) and [emulator guide](docs/emulator.md).
