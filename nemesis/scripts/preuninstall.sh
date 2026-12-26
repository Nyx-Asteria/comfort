#!/system/bin/sh
set -e
rm -f standalone/enabled
BAK="${ROOT:-}/data/nemesis/nyx-comfort-settings.bak"
STAGE="${ROOT:-}/data/local/tmp/nemesis/stage/nyx.comfort.gen5w"
# Nemesis invokes preuninstall on a replacement. Preserve settings only for that path.
if [ -f "$STAGE/NEMESIS.data" ] && grep -q '^id=nyx.comfort.gen5w$' "$STAGE/NEMESIS.data"; then
    if [ -f state/settings.json ]; then
        umask 077
        cp state/settings.json "$BAK"
        chmod 0600 "$BAK"
    fi
    exit 0
fi
rm -f "$BAK"
if [ -z "$ROOT" ] && [ -f standalone/apk-owned ] && [ ! -x /system/bin/hmgapid ]; then
    am force-stop dev.lemoyne.comfort >/dev/null 2>&1 || true
    out=$(pm uninstall dev.lemoyne.comfort 2>&1) || { echo "$out"; exit 1; }
    case "$out" in *Success*) ;; *) echo "$out"; exit 1 ;; esac
fi
exit 0
