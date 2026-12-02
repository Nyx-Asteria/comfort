# Comfort 2.0.0 — internal signing handoff

Branch 2.0.0. ID hmgapi-comfort; app dev.lemoyne.comfort; Android versionCode 16; API 19. Declared HMG-API floor >=1.0.0, pinned stable SDK 1.1.0. Original author credit retained. No RC suffix.

After final regression, approved icon disposition and explicit owner approval, run **Sign internal candidate** on branch 2.0.0 with the exact approved CI-green commit SHA. Internal artifacts only, no tag or publication. Reuse MOD_KEY / MOD_KEY_PUB (outer base64) and independently verified NCPU_SIGNER_UUID; supply retained APP_KEY_P12 (PKCS12, alias app, password example). If unavailable, owner must establish a persistent replacement and explicitly accept clean APK migration. No throwaway production keys. Verify SHA, signer and SHA256SUMS. Expected two archives: hmgapi-comfort-v2.0.0.zip and hmgapi-comfort-v2.0.0-hmgapi-usb.zip. Shared SDK CI still creates disposable compatibility wrappers; never distribute them. No keys accessed, signing not executed.

Back up settings and desired diagnostics before explicit removal of an old differently signed mod. APK certificate change may lose app data. Missing diagnostics/watchdog settings default OFF. Preserve provider authority/version and app ID. No automatic uninstall or signature bypass.

See docs/release-validation.md. Physical vehicle behavior remains unverified. Publication separately authorized.

## Owner execution

Run Actions → Sign internal candidate on branch 2.0.0 with the exact consolidated SHA after CI passes, or use GitHub CLI:

```cmd
gh workflow run release.yml -R Nyx-Asteria/hmgapi-comfort --ref 2.0.0 -f approved_sha=EXACT_CI_GREEN_SHA
```

Download the successful comfort-SIGNED-INTERNAL artifact, verify signer and SHA256SUMS. Publish only from the exact approved source SHA after verifying the signed artifact. Example from extracted signed artifact directory with RELEASE_NOTES.md copied from that approved commit:

```cmd
gh release create v2.0.0 hmgapi-comfort-v2.0.0.zip hmgapi-comfort-v2.0.0-hmgapi-usb.zip SHA256SUMS -R Nyx-Asteria/hmgapi-comfort --target EXACT_CI_GREEN_SHA --title "Comfort 2.0.0" --notes-file RELEASE_NOTES.md --latest
```

Do not publish disposable CI artifacts. Verify tag/release does not already exist. Physical vehicle testing remains outstanding.
