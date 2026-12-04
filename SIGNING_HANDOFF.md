# Comfort 2.0.0 — release handoff

Use Actions → Release → Run workflow on the current default branch 2.0.0. No SHA input is required. The selected revision runs the full reusable CI, verifies the retained signing key UUID, builds and tests the installable archives, checks SHA256SUMS and publishes the declared stable version with the release notes. Existing tags/releases are not overwritten. Manual CI is available separately; ordinary pushes do not run full CI.

Required configuration: MOD_KEY, MOD_KEY_PUB, APP_KEY_P12, and NCPU_SIGNER_UUID. Reuse the retained signing identities; no throwaway production keys. Back up settings before migration from another signing identity. Physical 2.0.0 vehicle validation remains pending.
