#!/system/bin/sh
set -e
umask 022
[ ! -x "${ROOT:-}/system/bin/hmgapid" ] || exit 1
mkdir -p standalone state run/dalvik-cache
rm -f standalone/enabled
# Native Nemesis has already installed the app. Do not install it a second time.
if [ -z "${ROOT:-}" ]; then
    [ "$(getprop sys.boot_completed)" = 1 ] || { echo "Android is not ready"; exit 1; }
    out=$(pm path dev.lemoyne.comfort 2>&1) || { echo "$out"; exit 1; }
    case "$out" in package:*) ;; *) echo "Comfort APK is not registered: $out"; exit 1 ;; esac
    chown 1000:1000 state run run/dalvik-cache
fi
BAK="${ROOT:-}/data/nemesis/nyx-comfort-settings.bak"
if [ -f "$BAK" ]; then
    cp "$BAK" state/settings.json
    rm -f "$BAK"
fi
if [ ! -f state/settings.json ]; then echo '{}' > state/settings.json; fi
if [ -z "$ROOT" ]; then chown 1000:1000 state/settings.json; fi
chmod 0755 state standalone
chmod 0644 state/settings.json
chmod 0700 run run/dalvik-cache
: > standalone/enabled
exit 0
