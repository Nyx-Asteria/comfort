#!/system/bin/sh
# Do not delegate, uninstall, or overwrite a different framework's APK.
set -e
[ -f app/Comfort.apk ] || { echo "Comfort APK missing"; exit 1; }
if [ -x "${ROOT:-}/system/bin/hmgapid" ] || [ -d "${ROOT:-}/data/hmgapi/mods/hmgapi-comfort" ]; then
    echo "HMG-API detected; install the dedicated HMG-API ZIP instead."
    exit 1
fi
# Native APK registration is responsible for installation and removal.
# Reject any already-installed owner before handing off to Nemesis.
if [ -z "${ROOT:-}" ]; then
    [ "$(getprop sys.boot_completed)" = 1 ] || { echo "Android must be fully booted"; exit 1; }
    out=$(pm list packages dev.lemoyne.comfort 2>&1) || { echo "Cannot verify installed APK: $out"; exit 1; }
    case "$out" in
        *package:dev.lemoyne.comfort*) echo "An existing Comfort APK is installed; remove it explicitly before proceeding."; exit 1 ;;
        "") ;;
        *) echo "Cannot verify installed APK: $out"; exit 1 ;;
    esac
fi
exit 0
