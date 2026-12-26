#!/system/bin/sh
set -e
umask 022
[ ! -x "${ROOT:-}/system/bin/hmgapid" ] || exit 1
mkdir -p standalone state run/dalvik-cache
rm -f standalone/enabled
# Avoid setting global boot properties or uninstalling on an APK certificate mismatch.
if [ -z "$ROOT" ]; then
    [ "$(getprop sys.boot_completed)" = 1 ] || { echo "Android must be booted for the RC1 install"; exit 1; }
    out=$(pm install -r "$PWD/app/Comfort.apk" 2>&1) || { echo "$out"; exit 1; }
    case "$out" in
        *Success*) ;;
        *) echo "$out"; exit 1 ;;
    esac
    : > standalone/apk-owned
    chown 1000:1000 state run run/dalvik-cache
fi
BAK="${ROOT:-}/data/nemesis/nyx-comfort-settings.bak"
if [ -f "$BAK" ]; then
    cp "$BAK" state/settings.json
    rm -f "$BAK"
fi
if [ ! -f state/settings.json ]; then printf '{}\n' > state/settings.json; fi
if [ -z "$ROOT" ]; then chown 1000:1000 state/settings.json; fi
chmod 0755 state standalone
chmod 0644 state/settings.json
chmod 0700 run run/dalvik-cache
: > standalone/enabled
exit 0
