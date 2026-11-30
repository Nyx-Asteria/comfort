# Comfort 1.2.0 — signing handoff

Branch 1.2; sign this document's containing commit after its CI passes. Prior 61989e3 CI 46509085585 passed. Upstream 1.1.11 baseline, local threshold provider for NCPU. ID hmgapi-comfort; Android app dev.lemoyne.comfort, versionCode 15. HMG-API >=1.0.0 manifest; SDK RC10 daa083717f07565ba16dc8a4d26291b7d68d3bf4. Original author attribution retained.

## Signing
Set MOD_KEY / MOD_KEY_PUB to outer-base64 encoded matching NCPU key files in Actions secrets. Set repository variable NCPU_SIGNER_UUID to independently computed trusted public-key UUID. Android APK signing is separate: supply APP_KEY_P12 (base64 of existing PKCS12, password example) to retain APK cert, If unavailable, create a new persistent PKCS12 locally (alias app, password example) and back it up before uploading it as APP_KEY_P12; a new certificate requires clean APK installation. CI never generates and discards a production APK signer. Run Sign internal candidate from branch 1.2 (not main); no auto-publication. Verify exact source SHA and SHA256SUMS. Four archives hmgapi-comfort-v1.2.0.zip, -hmgapi-usb.zip, -nemesis-package.zip and -nemesis-usb.zip. Do not use disposable CI artifacts.

## Migration
Backup Comfort settings before supported removal of old author-signed mod; restore settings after new install. APK certificate change may require app uninstall and loses local data; confirm backup before doing so. Original wrapper automatically removed old signer and app; this branch restores stock same-author checks instead. Do not bypass signature verification. Keep APK keystore securely for future updates. No keys accessed by assistant.

## Changelog and tests
Upstream 1.1.11 startup/wake, Bluelink and threshold UI improvements; optional version-1 NCPU get/adjust threshold bridge, six heat/vent IDs, unit guard, original automation ownership. Parked validation: standalone automatic comfort/startup, manual overrides, units, seat/steering wheel behavior, occupancy, NCPU reads and edits, restart persistence and settings reload, disable NCPU or Comfort independently. No vehicle or signed-build verification yet. Production release separately authorized.
