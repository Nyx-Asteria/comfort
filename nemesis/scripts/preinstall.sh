#!/system/bin/sh
# Do not delegate, uninstall, or overwrite a different framework's APK.
set -e
[ -f app/Comfort.apk ] || { echo "Comfort APK missing"; exit 1; }
if [ -x "${ROOT:-}/system/bin/hmgapid" ] || [ -d "${ROOT:-}/data/hmgapi/mods/hmgapi-comfort" ]; then
    echo "HMG-API detected; install the dedicated HMG-API ZIP instead."
    exit 1
fi
exit 0
