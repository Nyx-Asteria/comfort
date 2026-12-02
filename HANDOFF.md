# Comfort 2.0.0 — final source checkpoint

2026-12-02. Owner requests finalization. Final icon checkpoint 6f6d38c CI 46831143074 passed. Consolidated 37 development commits after retained 1.2 baseline cd1edc5 into seven meaningful checkpoints, with original history preserved at archive/2.0.0-pre-consolidation (6f6d38c). The six intermediate trees are identical to earlier CI-green development snapshots; final tree preserves all final runtime and artwork and adds documentation and signing CI gate. No runtime changes. Exact consolidated-head CI required. Owner-key signing and publication pending; GitHub connection cannot dispatch workflow or create release. No keys inspected. See RELEASE_NOTES.md, SIGNING_HANDOFF.md and docs/release-validation.md. Physical vehicle testing pending. OEM backgrounds/fonts deferred. Future Genesis black/charcoal and muted copper-orange theme recorded in docs/application-themes.md per owner screenshot; not implemented in 2.0.0.

Consolidated checkpoints (old → new):
- 55a80de → c891dc5: SDK/baseline
- b00d1ef → 4d187e9: cabin sessions and recovery
- 9c2523a → 10d9f20: native UI/watchdog/emulator
- 8980058 → ca4f625: resource research
- 500480f → f6b9f14: upstream standby and packaging
- 198d504 → 8d23e54: theme profiles and diagnostics
- 6f6d38c → final checkpoint (this commit)

Historical handoff below; superseded plans do not override this section.

---

# Comfort 2.0.0 — approved launcher artwork

2026-12-02. Owner approves transparent three-blade fan and orange circular ring (DOST review passed), requests 99×99 and official HMG-API icon conversion. Retain original colored 99×99 source in artwork/comfort-source.png. Used the stock v1.1.0 mkicon.sh implementation, default 58 px glyph; source normalized to centered 83 px content with low-alpha noise removed before resizing. Four exact generated PNG blobs verified by Git object SHA. As designed by upstream, mkicon replaces source orange/blue with stock cyan-purple day/night gradients and gray disabled variants; no opaque background. Replace all four manifest-referenced icons and APK day/night drawable resources. Latest functional CI 46797419692 passed; new CI pending. No runtime changes, no signing/release, no history rewrite. Owner's earlier separate icon work is superseded for Comfort only by explicit request; no other repos changed. Remaining visual approval of final launcher appearance and physical validation, then consolidation and signing.

---

# Comfort 2.0.0 — simplify Advanced and centralize diagnostics

2026-12-01. Theme commit 3dd6d9d CI 46793793927 passed all three; owner screenshot confirms Hyundai Dark and Kia rear-seat layout. Owner requests removal of pictured Advanced diagnostic/status/reset rows and logging in HMG-API. Advanced now only theme, watchdog enable and interval; also removed redundant watchdog status immediately above screenshot. No climate behavior changes. HMG-API pinned v1.1.0 LogsTab reads shared tag HMG-API and prefix [hmgapi-comfort]; ProblemPage records allowed logcat and exports USB report to HMG-API reports. Existing diagnostics_enabled remains false by default and strictly gated on published Boolean consent. Both app and daemon use centralized tag, bounded single-line/dedup filter; removed private journal/export/mount helpers and storage permission/ComfortLogs registration. No automatic report capture, no migration/deletion of old private files, old journals no longer accessible from Comfort UI. Central report may include other allowed system/mod diagnostics, retention managed by HMG-API. No upstream modifications. Updated tests/docs; CI pending; on-device log capture/report still needs verification. Icons untouched, no signing or history rewrite.

---

# Comfort 2.0.0 — selectable application appearance

2026-12-01. Prior combined regression 12782dd CI 46788368027 passed. Owner requests Advanced Kia / Hyundai Light / Hyundai Dark themes and new emulator APK, profile-compatible. Add portable pure Java AppTheme palette, original Kia colors/day-night unchanged, fixed Hyundai variants with blue accents and neutral backgrounds based on reference screenshots (approximate colors, no OEM asset claim). Shared config/schema codec app_theme defaults Kia, stable IDs, all edits preserve theme. UI rebuilds shared six pages on local or external theme change, keeps current page; custom toggles/spectrum neutral use palette. Compare operational settings excluding appearance so theme change does not cancel watchdog/in-flight recovery; actual operational changes still cancel. No climate command policy or hardware-profile changes; appearance ID ready for future profile system, not global profile sync. Emulator build includes theme and existing persisted codec, tests default/fallback/palette/copies and SDK setting publication. Owner handles icons concurrently: no icon changes/history rewrite. CI pending, emulator APK artifact via CI, visual/restart test outstanding. OEM background/font deferred. No signing or publication.

---

# Comfort 2.0.0 — combined functional regression and icon coordination

2026-12-01. Packaging 500480f CI 46787801586 all jobs passed. Owner is handling icons separately; do not touch icon assets or rewrite branch history while concurrent work may land. Add combined pure policy + simulated vehicle sequence for solo startup, late boarding, same-occupant manual off, unchanged-temperature skip, changed-temperature exact restoration, neutral off, summer ventilation and inactive/disabled gates. Correct emulator backend boarding acknowledgement and manual-run tracker seeding to match production. Package tests now verify actual SDK published legacy defaults and explicit opt-in/opt-out Boolean values. No production climate logic changes. Host integration is not execution of the actual APK or Binder transport. CI pending; final emulator/vehicle gates and signed artifacts remain. Consolidation deferred until icon work coordinated; no signing/publication. Handoff maintained.

---

# Comfort 2.0.0 — HMG-API release metadata and packaging cleanup

2026-12-01. Prior standby removal 79074cb CI 46787203414 passed. Set mod/APK 2.0.0 and versionCode 16; preserve IDs, author credit, SDK and runtime floor. Remove inherited Nemesis release wrapper and open.sh installer; retain conflict metadata and shared SDK compatibility tests (disposable wrapper artifacts not distributable). Add byte-identical HMG-API USB wrapper and host tests, exact approved SHA manual signing gate and two archive checksum checks. No signing/publication executed. Update README, signing handoff and validation checklist. Temporary icon transfer, final regression and consolidation remain. No runtime or companion changes. CI pending.

---

# Comfort 2.0.0 — remove external OpenLink standby dependency

2026-12-01. Prior amended USB export 436ceac CI 46784907131 passed all jobs. Upstream main reviewed at c2cb025b89adb2fa27301aa3d6e545fa10fabe02 (v1.2.0); baseline 32b5209 verified ancestor, stable SDK already adopted. Owner explicitly approves remaining shared standby change: remove /dev/.openlink-bt presence checks from BootReceiver, CabinDaemon and ComfortEngine, and remove unused marker argument from ComfortPolicy. Keep actual Micom OFF/DELAY_MODE/PREPARING_OFF, BCM ignition and Mobis screen sleep decision rules, existing completed gasoline session exception to dark-screen dormancy, cold-boot runway, HMG-API authorization and active-session command gating. No standalone Nemesis transport, settings or startup dismissal restored. Updated host cases for power states, unknown Micom, ignition-on dark-screen gasoline and awake screen; package guard rejects marker string in dex. No physical deletion of external file, no other mod edits. Potential increased service wakeups when external marker would previously suppress them; parked silent-wake, ignition-off, radio-off and QuickBoot vehicle tests still required. CI pending. Next metadata, packaging audit and final regression; temporary icon transfer unresolved. No release.

---

# Comfort 2.0.0 — manual USB diagnostic export

2026-12-01. Previous journal 7e57862 CI 46778462107 all three jobs passed. Add Advanced explicit Export diagnostic logs to USB action; never automatic, never enables logging, can export previously recorded data while capture OFF. HMG-API own registered ComfortLogs folder only, app-private current/rotated journal snapshot (512 KiB), exact cabin service-log tail (64 KiB output limit, strict own timestamp/severity/mod prefix records; no broad logcat or raw supervisor lines). Worker only on click, single-flight, mount ID/device guard adapted from Firmware-Dump, partial file + sync + rename; no cleanup on changed mount. App permission WRITE_EXTERNAL_STORAGE for API19 USB access; actual registered folder access/mountinfo visibility and hot-unplug race remain parked device gates. Cabin service unavailable reported separately; no recorded data produces no file. Emulator reports unsupported and excludes exporter. Host tests cover filter/bounds/path/mount/parser and read-only snapshot. Initial CI 46782610517 failed only package USB registration: pinned SDK ModRuntime requires a single folder name without spaces or slash. Corrected declaration, exact path validation and test to top-level ComfortLogs, amended original commit; fresh CI pending. No release or companion changes. Next final functional regression, packaging/version alignment, temporary icon actual transfer still pending. OEM background/font deferred.

---

# Comfort 2.0.0 — bounded opt-in diagnostic persistence

2026-12-01. Prior 2c40003 pin/emulator green; production CI still running at implementation start. App engine initializes lazy app-private DiagnosticStore (comfort-diagnostics/comfort.log plus .1, 256 KiB each); no directory/file creation until explicit consent and an event. No logcat duplication. Cabin process uses only gated stdout captured by HMG-API service supervisor; separate retention managed by SDK; do not read broad system logs. Existing consent gate retained, duplicate exact events suppressed for 30s via bounded 64-entry map, history cleared on detected disable, storage failures back off 30s, messages flattened/capped, raw command responses and exception messages replaced by categories/classes. Operational climate logic unchanged. No fsync per event; app writes synchronous small records only when opted in, actual I/O latency/permissions and daemon rotation require vehicle validation. New host tests for lazy directory, rotation/restart, bounds, oversized recovery, newline control and aliases, package separation. No USB export yet; next manual export of app journal and exact cabin service log, consent checks, USB mount safety. Temporary icon still needs actual asset transfer. CI pending; no release or companion changes.

---

# Comfort 2.0.0 — default-off diagnostic emission gate

2026-12-01. Owner finalizes visual scope; logging first. Add strict Boolean diagnostics_enabled default false to config/schema/shared codec and Advanced UI; all immutable config edits preserve consent. Production DiagnosticLog is sole Android Log sink, re-reads existing public state at emission (no polling thread, no cache that can keep stale consent); rejects missing/malformed state, disabled mod, absent/non-Boolean consent. App config edit to OFF locally vetoes immediately; other processes honor published setting at next emission; publication latency remains existing HMG-API settings path, not atomic across processes. Cabin daemon stdout duplication removed. Engine, daemon, Binder push bridge and threshold provider routed through gate; provider exception stack no longer printed. Emulator shares settings UI/codec but excludes actual production sink, so emulator does not write vehicle diagnostics. 13 host config tests plus package source/default checks. No persistent file writer or USB export yet, no new runtime file/permission changes. Existing message contents still require sanitization/low-noise review before persistent logging. CI pending; no device test. Approved temporary icon replacement still pending actual upload; no background/font changes. Next persistent bounded capture and manual opt-in USB export, final regression and packaging.

---

# Comfort 2.0.0 — temporary launcher icon approved

2026-12-01. Owner supplied original hom_climate_seat_handle_heat_climate_66.webp (99x99 RGBA, SHA256 e9688f92e1fbdf5b192e1cbf2bc3e1c07479d2b83f87c897787e69485dfa657f) as temporary icon; use this exact artwork, not the assistant-generated redesign. Lossless PNG conversion of decoded pixels prepared in chat (comfort-temporary-icon.png, SHA256 1b08b105663cc08acdaf5fdfbb5d5ab7b3ddfe03a8f802439949fe30c44848d9). Final icon redesign deferred; packaging substitution still pending because uploaded image bytes have not been transferred to GitHub. Preserve alpha, verify existing launcher icon slots and APK icon resource; no other visual changes. No source/package asset replacement in this documentation commit. Next priority remains opt-in logging.

---

# Comfort 2.0.0 — mandatory opt-in logging policy

2026-12-01. Owner explicitly requires all logging for our mods/purposes OFF by default; applies across the mod portfolio, not just Comfort. Comfort 2.0.0 logging release gate: master diagnostic capture default false for fresh install, missing/invalid setting and upgrades without explicit opt-in; default false for detailed/verbose/packet/session logging and any automatic USB export; never create or append diagnostic files, buffer events, or produce mod-owned logcat/stdout diagnostics before consent; disabling stops collection/export promptly, no implicit enable on connection, restart, manual climate check or error. Explicit user-requested export of previously recorded logs is separate from capture and is not automatic; retain bounded storage and sanitization when enabled. Live operational UI state and control telemetry required for automation are not diagnostic logging. OEM/HMG-API/OS-owned logs are outside mod control. Audit found existing unconditional android.util.Log calls in ComfortEngine and CabinDaemon stdout/logcat; these and other mod-owned emitters must be gated as part of logging implementation, including early startup and separate daemon process, fail closed on unavailable settings. Test fresh, upgrade/missing config, enable/disable, restart, storage and USB off behavior. Do not silently reinterpret previous logging preferences from companion projects as current defaults. No companion changes authorized/executed in this checkpoint; audit them in their own development cycles. This commit records policy only; runtime logging work remains next. OEM background/font still deferred.

---

# Comfort 2.0.0 — release scope: OEM background and typography deferred

2026-12-01. Owner explicitly defers authentic OEM background and typography/font integration to a later 2.0.x patch; neither blocks 2.0.0 development, signing, or release. Retain approved six-page adaptive layout, existing gradient and system typeface. Firmware Dumper 1.1.1 remains the future collection vehicle for missing framework/font assets; do not require its installation/capture before 2.0.0. Preserve existing private APK inventory evidence; no need for more OEM background/font investigation in this release cycle. Launcher icon remains a separate open visual task unless owner defers it. Next priority: persistent low-noise diagnostic logging and USB export, outstanding passenger boarding/watchdog coexistence and final emulator regression, production packaging and parked vehicle validation. No runtime or companion changes, no publication.

---

# Comfort 2.0.0 — firmware collection version correction

2026-12-01. Owner clarified patch increment from latest firmware dumper version. Firmware-Dump 1.1.1 (branch 1.1, f423e148d7ebc06d051ada016524223718b2d05e) supersedes the 1.0.1 checkpoint below; retains all 1.1.0 behavior and adds the same missing OEM framework/fonts targets. CI and signing pending; no new vehicle capture. Use 1.1.1, not 1.0.1, for next authorized collection. Prior branch preserved, no Comfort runtime change.

---

# Comfort 2.0.0 — missing OEM assets queued in Firmware Dumper 1.0.1

2026-12-01. Owner currently has no HMG-API installed; requested missing files added to firmware dumper 1.0 patch line. Firmware-Dump branch 1.0 commit 7fad68bf1b1af5ee09ca16b7122fffe65ec6ec3a adds framework-res.apk, exact candidate system/vendor font XML configuration and bounded nonrecursive /system/fonts and /vendor/fonts discovery (TTF/OTF/TTC). Existing 37 baseline hash skips retained. Existing Settings and launcher APK/ODEX archive files not newly requested. CI 46772595585 and 46772595168 pending at checkpoint; unsigned candidate, no device capture yet. Separate 1.1 branch untouched. Await next authorized USB capture for missing resource evidence; continue existing APK research meanwhile. Comfort source unchanged.

---

# Comfort 2.0.0 — OEM resource inventory evidence

2026-12-01. Recovered approved layout source 9c2523a; verified CI 46769646778 passed. Owner-authorized targeted private LFS inventory run 46770722361 completed with all five size/SHA-256 checks and resource table dumps successful, zero failures. GeneralSettings com.android.generalsettings default/Arabic setting_tab_content.xml uses drawable/main_bg (0x7f0200bc, XML); separate co_bg_main PNG exists. Settings_W com.android.settings references framework drawables 0x01080110 and 0x01080112. ThemeSettings tab references 0x7f020097. Launcher com.android.launcher3 contains assets/fonts/CubeN.ttf, but Settings actual typeface is not established. Archive contains neither framework-res.apk nor system font configuration. Private research second-pass commit d676577ed61bd64c6ce3321affe073a84ea958f8 traces exact XML/resource mappings and PNG dimensions; execution unverified at checkpoint. Retain gradient and system font pending evidence; no OEM bytes bundled, no layout or policy change, no release. Next inspect second-pass logs and integrate only verified installed-resource lookups with fallback. Then persistent logging/USB and outstanding passenger boarding/watchdog regression.

---

# Comfort 2.0.0 — approved adaptive General layout

2026-12-01. Prior 6365ea5 CI 46755637714 passed all three jobs; owner completed guided emulator validation, then approved all UI and corrected rear layout. General keeps front row and centers rear row in same right column, enlarges temperature and lowers spectrum only when rear seats present, removes visible device state labels while retaining spoken state/occupancy and differentiates unknown via hollow bars. No other UI or climate policy changes. Background next: exact private APK paths found but connector returns LFS pointers only, so cannot inspect bytes or verify resource ID. Need local resource inventory; fallback retained. No proprietary assets copied, no release or companion changes. CI pending; next actual emulator layout verification plus background investigation. Prior passenger boarding/watchdog coexistence regression remains outstanding.

---

# Comfort 2.0.0 — temperature-authoritative optional watchdog

2026-12-01. Prior cabb613 CI 46753487613 passed all jobs. Owner emulator screenshots verify six pages, indicators, unknown telemetry, persistent thresholds; requests watchdog ignore inferred state holds and temperature affect levels/off. Verified HMG-API v1.1.0 Commands.java supports combined seat step off/low/medium/high and wheel on/off. Watchdog now plans exact configured targets including level/mode/off, bypasses inferred adjustment holds only for watchdog, compares fresh temperature/config/occupancy and exact readback on retries; unchanged temperature remains skip. Disabled policies not managed; passenger occupancy gate retained, unknown state deferred, neutral disabled ventilation preserved. Initial startup, recovery, late boarding retain conservative prior behavior. Same-band changed temperature may reconcile mismatch. Emulator supports off and profile k5_ex/rear_heat_test or has_rear_heated_seats true/false, existing overrides unchanged; default K5 EX no rear. Added host checks, docs/UI description. No vehicle testing, no companion changes or release. CI pending. Retest startup, watchdog off and levels, rear two-level fallback on vehicle.

---

# Comfort 2.0.0 — optional emulator rear-seat equipment

2026-12-01. Previous fixed spectrum 22e5293 CI 46752208789 passed all jobs; owner confirmed first actual standalone emulator General screen looks good. Owner asks quick checks and ability to test rear seats. Emulator-only rear_seats override none/both/left/right, independent rear_left/rear_right heat/off/unknown injection and policy writes, dynamic capability snapshots used for all shared policy calls. Default/reset DL322 K5 EX still no rear heat; removing equipment clears state, invalid patches atomic, rear ventilation rejected. Synthetic heat3 supported for UI coverage, not assertion of real hardware levels. Added host signal tests and command documentation. Production UI, backend, SDK, signing and companion repos unchanged; no release. CI pending. No direct emulator execution by assistant. Next verify artifact and owner rear UI/automation feedback; logging and OEM asset integration outstanding.

---

# Comfort 2.0.0 — fixed-band temperature spectrum

2026-12-01. Prior demo refinement 928d866 CI 46750850574 passed both production and emulator; prior artifact 15540704183. Owner approves demo design, requests fixed color band geometry with changing threshold labels and ambient marker only. Shared KiaControls spectrum now seven equal-width bands, fixed palette for equipped hardware regardless automation switches, six boundary labels, category captions below. Pure CabinDisplay piecewise interpolation in native temperature unit, clamps endpoints, handles equal thresholds using highest-level precedence, unknown hides marker. Heat-only hardware uses neutral continuation, no unsupported vent labels; no backend changes. Extra ten layout units for threshold label row. Added 21 host checks (including loop) covering geometry, labels, changed thresholds, units, toggles, clamping, duplicate boundaries and absent vent. Endpoint domain follows previous nominal bounds extended for extreme configuration; this is a UI mapping choice, not a change to thresholds. New CI pending; no visual emulator or vehicle test by assistant. No release, version/signing, companion or OEM asset changes. Next owner tests newest dedicated emulator artifact; logging and true OEM background/icon/font still outstanding.

---

# Comfort 2.0.0 — demo-aligned native layout refinement

2026-12-01. Previous standalone emulator d9b5fb3 CI 46749964597 all jobs passed; emulator artifact 15542915371 verified. Owner shared screenshot of earlier APK with unknown rear capability and requested remove top-left back control, prefers demo icons/indicators/spectrum/layout. Updated shared Activity, KiaControls and ComfortIcons: remove back, shrink centered header 46→32 units, compact six-row icon nav with accent strip, General temperature/spectrum beside three borderless climate indicators, outlined seat geometry, horizontal stage segments, binary wheel, flat red/peach/neutral/blue spectrum using live thresholds and marker, smaller settings and inline status/manual check. Rear rows remain capability gated; no change to hardware detection or backend. Passenger occupancy remains visible in Passenger Settings and tile accessibility description. Shared production and emulator UI unchanged in contract; no production/simulator logic, signing, OEM asset or companion changes. No screenshot rendered by assistant; dimensions/colors are interpretation of user demo, pending visual review. New CI pending. Both handoffs required. Next: verify both jobs, provide emulator artifact and iterate on actual feedback. No release.

---

# Comfort 2.0.0 — standalone API19 emulator target

2026-12-01. Prior watchdog diagnostics 1215753 CI 46747336458 passed. Owner has Windows Android 4.4.2 x86 emulator 1920x720 240 dpi and explicitly requests standalone emulator build. Add shared ComfortUiBackend interface and production factory/adapter preserving real engine/service behavior, shared settings JSON codec, source-set-specific forceDark flag. Emulator source outside mod folder, separate application ID and manifest with launcher and explicit adb receiver only, no INTERNET permission, real daemon/service/provider/client or production engine; same MainActivity, resources, widgets, policy and telemetry DTOs. Fixed DL322 K5 EX equipment, independent seat/wheel state, outside F/C, occupancy, ignition, gear, connection, units; validated atomic SET, QUERY, CHECK, ADVANCE, RESET, RESET_SETTINGS; local settings persisted with production codec; telemetry in memory; uses shared policy for simulated initial/boarding/watchdog and holds (not real transport/recovery). Separate standalone APK CI job with API19 Android SDK, v1 disposable signing and artifact, host signal tests, package checks both ways. Production identity/version/signing unchanged. Shared OccupantSignalProbe contains unused reflective/loopback helpers but simulator only constructs its data models and calls no OEM or network APIs; production components explicitly excluded. Emulator build does not prove actual OEM behavior or UI appearance; CI pending, no emulator run performed by assistant. Docs emulator.md complete Windows CMD commands. Next verify CI and provide artifact. No release or companion modifications.

---

# Comfort 2.0.0 — watchdog diagnostic UI and emulator artifact guidance

2026-12-01. Prior control refinement bb3c8ae CI 46743070592 passed; test artifact 15538357799 mod-test-packages available (14-day retention). User has normal Android 4.4.2 emulator; direct APK/Activity instructions added. New pure watchdog Status reports next due, actual scheduled evaluation timestamp (not seed), result incl unavailable/unchanged/no targets/held/cancelled/round resolved or incomplete. Completion uses Check identity and reset invalidates stale results. Engine snapshot presents gating, countdown, last evaluation age and outcome; Advanced bindings display them, no extra worker or polling. Nine host checks. Watchdog log reports actual eligible target count, not original unfiltered plan. Resolved command round is not proof of hardware activation. Existing old config snapshot may transiently show prior countdown until next worker publication. No OEM assets changed; actual background/icon/font remain pending; no emulator/vehicle validation, no local Android compile, no release or companion changes. CI pending. Next: user visual feedback, OEM asset resolution, persistent low-noise logging and USB export.

---

# Comfort 2.0.0 — native control and telemetry presentation refinement

2026-12-01. Prior native UI 34b4054 CI 46740139104 passed. Add KiaControls native CompoundButton switches with non-dispatching snapshot binding, compact graphical seat/wheel tiles (front plus capability-gated rear), explicit unknown vs off, binary wheel, colored seat bars. Pure CabinDisplay maps canonical combined state before fallback, refuses conflicting fallback levels, and uses existing threshold normalization to disable end-stop stepper buttons. Watchdog stepper enforces 1–10 and disables when off. Rear policy separators hide with their rows. Added 15 host checks plus package assertions, plain Android 4.4.2 emulator direct launch guidance. No mock vehicle data or separate settings store in production. No OEM assets changed; exact background/icon and font still unresolved. No local full Android compile or emulator render; new CI pending. UI remains dependent on actual HMG-API for authoritative settings persistence and commands; ordinary emulator can inspect layout but cannot prove OEM behavior. No companion changes or release. Next validate build and asset integration, refine watchdog diagnostic display and logging.

---

# Comfort 2.0.0 — native Kia-style interface first implementation

2026-12-01. Previous startup removal b00d1ef CI 46739196053 passed. Replace legacy three-tab M3 MainActivity with six native Android API 19 pages: General, Seat Heating, Seat Ventilation, Steering Wheel, Passenger Settings, Advanced. Center title, leave SystemUI status bar untouched, flat settings rows, weighted sidebar, square steppers and stateful text controls, day/night palette. Live engine snapshot binding with config sequence guard; controls use existing immutable config mutations and engine applyUserConfig, manual climate check uses existing API; no UI vehicle writes. Watchdog toggle/interval and threshold reset wired. Trim-based visibility and binary wheel state, unknown telemetry remains unknown; seasonal spectrum reused. Added KiaUi package check. Original M3 widgets retained for spectrum until redesign cleanup. Exact OEM background and icon not yet integrated: archive has hkmc-res.apk and launcher APK as LFS pointers; icon-pack repo contains Kia climate/comfort PNG paths. Need actual bytes/resource names and permission/provenance review before distribution; fallback original gradient and old launcher assets intentionally retained. First layout uses relative width scaling and scroll containers; visual geometry, status bar behavior, touch sizing, typography, theme changes, configuration persistence and emulator validation outstanding. No companion changes, release or local full compile. CI pending. Next validate UI, locate exact OEM background/icon, refine visual parity and diagnostics.

---

# Comfort 2.0.0 — startup notice functionality removed

2026-12-01. Previous session checkpoint 6ec3e0e CI 46733780701 passed. Owner explicitly requests entire startup dismissal removal. Remove both daemon and engine dismissal paths, welcome tracker, manual trigger, status/UI and settings, startup_notice permission and dismissal-only Park guard. Rename daemon to CabinDaemon and service cabin; preserve UID-1000 telemetry, app_process supervision, QuickBoot wake sequence, silent standby, cold-boot projection runway, climate startup/boarding/recovery/watchdog, app/mod IDs and version-1 threshold provider. Old welcome fields ignored on migration, no longer serialized. Package tests assert old permission, daemon/tracker and settings absent. Current legacy UI retained pending redesign, updated name/overview/docs. Legacy Nemesis wrapper and conflict list retained pending separate packaging audit; no standalone runtime added. NCPU no-retry hypothesis noted for its own project; accepted Binder transactions with absent feedback do not establish cause. No companion changes. CI pending, no local full build or emulator/vehicle validation. Next verify CI, native interface asset audit and implementation.

---

# Comfort 2.0.0 — continuing sessions and poweroff generation guards

2026-12-01. Prior initial recovery 93d5696 CI 46730309045 passed. Add generation-aware DriveTracker completion and command checks so explicit poweroff, wake/suspend reset or completed-drive OFF reset invalidates old work. Startup wait checks generation; completion refuses old token; manual and automatic command rounds and two-step fallback revalidate token. Continuing completed gasoline session can run watchdog/recovery with display off only on positive ignition ON; dark initial wake still gated and legacy Park fallback unchanged. Existing silent-wake marker still overrides dark standby. Added ten host assertions. This mitigates, but cannot make Binder transaction and poweroff atomic; existing daemon wake sequence and process death persistence still need vehicle evidence. Cached ignition may allow a final telemetry poll after display off, and actual parked transition behavior needs validation. No local full build, emulator or vehicle verification. CI pending. No companion changes or release. Next startup notice removal while retaining cabin daemon and wake lifecycle.

---

# Comfort 2.0.0 — bounded initial command recovery

2026-12-01. Prior watchdog 621b96e CI 46727453206 passed. Automatic startup now runs one command round, retains only unresolved actions and schedules at most five additional rounds at 15-second intervals within a 120-second window. Separate from optional temperature watchdog; no new timer/thread/poll. Existing explicit manual checks, late passenger boarding and recurring watchdog retain existing bounded retry loop. Recovery cancels on inactive session, changed config/unit, explicit poweroff, new initial/manual check, exhausted budget or deadline; permanent refusals, satisfied, preserved and held devices do not enter remaining queue. Re-evaluate target at recovery time; changed bands/occupancy cancel stale target, invalid ambient defers. Generation guard protects queued recovery from explicit poweroff. Added host queue tests. 15s interval is a conservative implementation choice (not user-selected); validate against real boot timing. Current round can still block on IPC and verification; no atomic OEM command/power-off guarantee, no process-restart persistence, no vehicle/emulator test or local full compile. CI pending. No companion changes or release. Next: finish lifecycle/diagnostics and startup removal; emulator UI testing useful after native UI implementation.

---

# Comfort 2.0.0 — optional temperature watchdog runtime

2026-12-01. Prior 34895c7 CI 46726655944 passed. Optional watchdog_enabled defaults false and watchdog_minutes defaults 5 (clamp 1–10), preserved across configuration copies and JSON persistence. Worker-driven monotonic scheduler seeds from startup, skips unchanged/invalid temperature, re-arms on interval changes, invalidates comparison on policy/unit changes. Recurring checks compare positive targets by band, preserve active modes and observed adjustments, reuse command preflight, no new polling/thread or automatic off/mode switch. Startup and late boarding remain separate. Added 19 host checks. Native Advanced UI, last-check display, separate bounded initial recovery, and restart/session lifecycle improvements remain outstanding. Non-EV display-off pauses recurring checks for now. No local full build/vehicle validation; new CI pending. No release or companion changes.

---

# Comfort 2.0.0 — BCM/DATC coexistence and listener retry audit

2026-12-01. Prior 0ee11d9 CI 46726068841 passed. Read-only review of projection 1.0 source (b2a4838), HMG-API v1.1.0 and Comfort: independent listener registrations on BCM/DATC; projection writes front seats via USM and wheel via VR, Comfort delegates writes to HMG-API; threshold provider remains settings-only. No evidence that Comfort blocks projection writes; cannot prove service supports simultaneous listeners on target firmware from client source. Found Comfort missing-listener branch bypassed registration backoff, and unregister discarded token even on failure or missing method. Added pure registration eligibility helper and seven host checks; backoff all attempts including service absent, retain potentially registered token on ambiguous failure, rotate only after own exact unregister succeeds or service death, eliminate generic unregister fallback, invalidate dead-service cache, normalize wheel to binary. No new listeners or vehicle writes. Preserve existing callback parcel response handling pending firmware-specific review; stale in-flight callbacks and callback generation isolation still need validation. If unregister absent/fails, prefer existing token and unavailable reading rather than accumulating registrations; service-specific behavior requires vehicle test. No companion changes, release, local full build, or vehicle validation. CI pending. Next: bounded recovery and optional watchdog; review listener generation and source attribution with logs.

---

# Comfort 2.0.0 — per-device observed adjustment protection

2026-12-01. Prior 2620207 CI 46725456518 passed. Added ClimateAdjustmentTracker in pure-Java policy and fed existing merged telemetry into it without additional polling. Valid combined BCM seat states (2..8) and binary wheel states track active-to-off, mode or level changes as conservative per-device holds; off-to-active (including Comfort's own positive commands) does not create hold. Unknown samples do not replace baseline; two consecutive confirmed power-off samples or explicit poweroff clear holds. Automatic startup/boarding retry and verification respect holds, explicit user climate check bypasses hold but retains command preflight and does not erase it. Holds are scoped to the drive, including passenger seat; subsequent occupants may not receive automation if that seat was changed earlier in the same drive (conservative choice). Fifteen host checks added. This does not identify physical versus CPUK5 versus OEM timed reductions, and cannot see between-sample changes; seats lacking canonical combined telemetry do not infer holds from separate fallback levels. In-memory only; process restart and asynchronous poweroff race remain outstanding. No new polling, watchdog runtime, companion or packaging changes. New CI pending, no local full compile or vehicle validation. Next: confirm CI and audit CPUK5/BCM listener compatibility, bounded recovery/watchdog integration.

---

# Comfort 2.0.0 — cooperative command preflight

2026-12-01. Previous 4d05964 CI 46724083483 passed. Owner explicitly retains Park fallback only for unavailable ignition. No gear policy change. Add per-round fresh telemetry read before initial send/retry and classify actions SEND/SATISFIED/PRESERVE/DEFER. Skip already active desired mode even if level differs, preserve opposite active mode, defer unknown state, revalidate passenger occupancy, settings and supported hardware. Positive wheel commands require known off. Stop rounds on inactive session or changed config; failed reads consume bounded attempts without blind writes. Verification uses same classifier so opposite active mode is not retried. Thirteen host regression cases added. Conservative known-off fallback uses combined state or separate zero readings (heat-only supported). Current preflight is one snapshot per round, not atomic per write; OEM cache delay and same-state manual off between samples remain unresolved. No claim of full manual attribution or BCM listener coexistence; need actual K5 telemetry and CPUK5 integration evidence. Additional reads measured later; no watchdog runtime yet. No local full build, CI pending; no vehicle test or release. No companion changes.

---

# Comfort 2.0.0 — ignition-aware session gating

2026-12-01. Prior 44d0f18 CI 46723579283 passed. Existing policy required Park for non-EV sessions even with explicit BCM ignition ON. Accept an interactive ignition-ON cabin regardless of gear; retain EV-ready authority, dark-wake exclusion and legacy Park/seat-ready fallback when ignition unknown. Explicit ignition OFF now blocks stale BCM state and two consecutive OFF samples rearm drive tracking; interrupted samples reset the counter. Display sleep/wake alone no longer resets the climate tracker when ignition is ON or unknown; explicit QuickBoot power-off remains supported. Startup wait detects explicit ignition loss even with unavailable EV readiness. Added host tests for gasoline in Drive, missing gear, dark wake, stale seats, unknown ignition, EV compatibility and debounce. No new vehicle commands or watchdog implementation. Remaining issues: actual K5 signal provenance and remote-wake behavior, dark standby marker and lifecycle wake-reset handling, fresh per-device checks before command/retry, session persistence and manual override attribution. No vehicle validation, local full compilation not performed; new CI pending. No package/version/signing/companion changes.

---

# Comfort 2.0.0 — watchdog interval requirements

2026-12-01. Owner approves recurring temperature watchdog default check interval of five minutes, adjustable from one to ten minutes in one-minute increments. Supersedes earlier 30-second proposal. Persist and validate interval; reuse existing telemetry, skip unchanged temperature, do not conflate interval with initial command recovery window or manual override hold. Watchdog remains entirely optional (proposed default off). Previous specification checkpoint 3d6e149 CI 46722902152 passed. Documentation-only clarification; no runtime scheduler/settings implementation, no package/signing/companion changes. New CI pending. Next development task remains gasoline ignition/session and command arbitration audit.

---

# Comfort 2.0.0 — optional recurring temperature watchdog clarification

2026-12-01. Owner clarifies watchdog is an optional recurring temperature reevaluation during the drive, equivalent to reevaluating startup climate policy only when reported ambient temperature changes. Separate this feature from bounded initial failed-command recovery and ordinary startup/late boarding. Reuse existing telemetry/worker; skip unchanged and no-op target bands; no repeating blocking startup sequence. Prefer preserving recent intentional per-device changes (wheel off, opposite seat mode, level changes). Proposed default off, 30 s check, conservative per-session hold; exact manual attribution, hold semantics and timing remain to validate. No new automatic off/mode-switch behavior approved. Previous occupancy checkpoint 9c854a9 CI 46721356413 passed. Documentation only; runtime watchdog not implemented, no version/signing/companion changes. Current CI pending. Next: gasoline ignition/session and command arbitration audit, then separate recovery/watchdog implementation.

---

# Comfort 2.0.0 — passenger occupancy recovery

2026-12-01. Previous source 55a80de CI 46720921800 passed. Fix passenger-only-when-occupied policy: unknown/null occupancy defers both heat and ventilation, in either unit; preserve unconditional passenger mode when the option is disabled. Existing active passenger seat remains untouched. Unknown at initial session no longer falsely marks passenger handled; late boarding path can act after reliable occupancy returns. Preserve pre-existing passenger activation in tracker even if sensor initially unknown; unknown/interrupted samples reset debounce counters but never clear the handled latch. Added regression coverage, adjusted explicit follower-policy fixtures to disable occupancy detection when testing unconditional following. No SDK, signing, package metadata or companion changes. New CI pending; vehicle verification pending. This is initial planning/boarding gating, not a complete manual command arbiter: occupancy revalidation during retry, user-off races, ignition/session detection, delayed command recovery, and sensor interpretation on gasoline K5 remain next. Local full test not available via current GitHub-only source access; CI is authoritative for compile and host tests.

---

# Comfort 2.0.0 — release versioning correction

2026-12-01. Owner explicitly drops RC labels. First full release 2.0.0; subsequent fixes 2.0.n. Track unpublished work by SHA and CI run; full releases only, no prerelease suffix. No tag, publication, runtime or signing changes here. Prior SDK checkpoint CI 46719936962 observed completed / success. New documentation checkpoint CI pending. Next work unchanged: verify CI and backend audit.

---

# Comfort 2.0.0 — initial baseline checkpoint

2026-12-01. Branch 2.0.0 created directly from verified fork 1.2.0 cd1edc5474847032660fa406f90c55adc30dc0f8 (CI 46518952267 passed). Target 2.0.0, not 3.0.0; no RC suffixes. See [development specification](DEVELOPMENT_PLAN.md) for approved UI and staged requirements. Steering wheel strictly on/off in UI, policy and readback, no multi-stage display.

Upstream v1.2.0 c2cb025b89adb2fa27301aa3d6e545fa10fabe02 is one commit from v1.1.11; mostly standalone Nemesis runtime/packaging. Selectively adopt official HMG-API 1.1.0 release SDK with published upstream pin, matching reusable CI workflow, and enable 2.0.0 pushes. Release SDK also matches build.sh's existing version/checksum loader. Remaining upstream changes require individual audit (standby marker removal, receiver behavior and shared lifecycle). Do not merge standalone command transport or packaging. Existing legacy Nemesis wrapper remains inherited pending HMG-only packaging cleanup. No runtime Java, manifest, signing or publication changes in this checkpoint; APK/mod still 1.2.0 until release metadata stage. Manual signing stays gated to 1.2. CI for new commit pending. OEM assets not copied; confirm actual runtime paths and permitted use. Next: verify CI, audit upstream runtime changes and ignition/telemetry safety. No vehicle testing.

---

# Comfort — manual signing gate correction

Prior abc68c7 CI 46518465213 passed but static inspection found tag-only version gate left in manual workflow. Correct to exact 1.2.0 on 1.2; require owner-retained APP_KEY_P12 even for clean APK certificate migration so CI cannot generate a throwaway production APK key. No runtime changes. New CI pending; owner signing not executed. Existing historical clean-install input is superseded.

# Comfort 1.2.0 — approved signer migration

Prior 61989e3 CI passed. Owner approved NCPU signer due to lost author keys. Manual internal signing only, require configured expected UUID, no release permission. APK signing certificate is independent; require existing APP_KEY_P12 or explicit clean-install approval. Removed inherited automatic uninstall-on-author-change from packaging wrapper; supported explicit removal and backup instead. Preserve original upstream credit, runtime and provider. Added SIGNING_HANDOFF.md. CI pending; manual signed workflow not run, no key access or publication.

# Comfort 1.2.0 — version family (2026-11-30)

Owner approved 1.2.0 based on upstream 1.1.11 plus local optional NCPU threshold feature. Branch 1.2 derives from 7e59f9e; preserve 1.1, main and upstream ancestry. Bump mod and APK metadata (versionCode 15), retain mod ID, application ID, provider contract, source SDK pin and existing signing configuration. Update fork repo metadata; preserve upstream authors array and attribute fork feature in README. Add manifest version consistency guard. No public release; release workflow requires separate signing identity and publication review before tagging. Current upstream signer UUID is inherited, not verified as fork signer. No claim of permanent key availability. No runtime automation changes. Prior CI check and new CI to be verified. Historical handoff below.

# Comfort 1.1 maintenance handoff — 2026-11-30

Owner requests upstream synchronization and NCPU compatibility only. Fork main cf19f6e remains unchanged; upstream lemoyneiv/hmgapi-comfort 32b5209 (v1.1.11, RC10 SDK) contains six commits since common base fae56f8; fork has two local commits. Active maintenance branch 1.1. Merge uses upstream tree, preserves existing local ThresholdProvider and manifest registration for optional NCPU integration, preserves exact RC10 SDK source pin and permanent signing infrastructure. Upstream CI pin-check syntax retained (fixes malformed local sed), enable 1.1 CI. No release, no new version, no NCPU edits.

## Compatibility
NCPU 1.0 dade1ce ComfortThresholds client expects dev.lemoyne.comfort.thresholds, version 1, get/adjust and six threshold IDs, metric unit guard; existing local bridge retained unchanged and upstream ComfortConfig identical. Upstream ComfortEngine still exposes relevant methods; compile and behavioral validation needed. Upstream includes startup/wake improvements, threshold UI sync fix and packaging changes; preserve upstream behavior, no new local features. Check upstream settings write synchronization with bridge and validate on K5 before release. No vehicle tests. CI pending. Handoff maintained every commit.

Merge verified against upstream: zero behind, only CI, handoff, manifest provider registration, ThresholdProvider and SDK pin differ. Added CI structural contract guard for existing provider authority, version and six thresholds; no runtime changes. Branch creation did not trigger CI, this push requests it. Compile and vehicle testing remain pending.

Unpublished first 1.2 checkpoint 164d296 failed CI 46508314730 solely on upstream authorship assertion. Corrected by preserving original upstream authors metadata (not weakening its regression test); amended with expected-head lease, no published refs affected. Fresh CI pending.
