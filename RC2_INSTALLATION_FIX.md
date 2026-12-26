# RC2: Nemesis install lifecycle correction

RC1 failed on a physical Gen5W_M running Nemesis: Android's package manager
returned INSTALL_PARSE_FAILED_INCONSISTENT_CERTIFICATES on a clean install.
Nemesis's native installer documents that this error is also returned on HMG
KitKat by its OEM post-boot APK installation restrictions, independent of
a pre-existing APK certificate. RC1 used a manual postinstall APK install
instead of Nemesis's supported application declaration.

RC2 uses the documented native kind=apk package declaration. The native
installer owns app registration, launch and removal. Comfort does not write
system properties or implement its own platform installation workaround.
The package ID, Android application ID and existing owner signing keys are
unchanged. CI verifies the actual APK's API-19-compatible signature.

For this test, remove the old Nemesis Comfort package before installing RC2.
The preinstall hook rejects any remaining Android Comfort APK before native
installation, rather than delegating a conflicting application's removal.
Back up settings before an explicit uninstall if needed.

The cabin service now waits for successful postinstall readiness, registered
APK and complete boot rather than rapidly exiting when started early.
No vehicle-control, watchdog, startup policy, theme or other UI changes in RC2.

Hardware gates: install succeeds, launch Comfort, cabin service remains alive,
settings remain readable, then perform RC1's parked functional test plan.
