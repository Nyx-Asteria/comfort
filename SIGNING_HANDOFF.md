# Comfort 2.0.0 — internal signing handoff

Branch 2.0.0. ID hmgapi-comfort; app dev.lemoyne.comfort; Android versionCode 16; API 19. Declared HMG-API floor >=1.0.0, pinned stable SDK 1.1.0. Original author credit retained. No RC suffix.

After final regression, approved icon disposition and explicit owner approval, run **Sign internal candidate** on branch 2.0.0 with the exact approved CI-green commit SHA. Internal artifacts only, no tag or publication. Reuse MOD_KEY / MOD_KEY_PUB (outer base64) and independently verified NCPU_SIGNER_UUID; supply retained APP_KEY_P12 (PKCS12, alias app, password example). If unavailable, owner must establish a persistent replacement and explicitly accept clean APK migration. No throwaway production keys. Verify SHA, signer and SHA256SUMS. Expected two archives: hmgapi-comfort-v2.0.0.zip and hmgapi-comfort-v2.0.0-hmgapi-usb.zip. Shared SDK CI still creates disposable compatibility wrappers; never distribute them. No keys accessed, signing not executed.

Back up settings and desired diagnostics before explicit removal of an old differently signed mod. APK certificate change may lose app data. Missing diagnostics/watchdog settings default OFF. Preserve provider authority/version and app ID. No automatic uninstall or signature bypass.

See docs/release-validation.md. Physical vehicle behavior remains unverified. Publication separately authorized.
