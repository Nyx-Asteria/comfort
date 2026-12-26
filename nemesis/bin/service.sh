#!/system/bin/sh
# Nemesis svcmgr owns restart, not a redundant shell restart loop.
set -e
DIR=$(cd "${0%/*}/.." && pwd)
APK="$DIR/app/Comfort.apk"
# The supervisor may start us before postinstall has completed. Stay idle until
# the APK, settings and Dalvik data directory are all prepared, not crash-loop.
while :; do
    if [ -f "$DIR/standalone/enabled" ] && [ -f "$APK" ] &&
       [ -f "$DIR/state/settings.json" ] && [ -d "$DIR/run/dalvik-cache" ] &&
       [ ! -x /system/bin/hmgapid ] && [ "$(getprop sys.boot_completed)" = 1 ]; then
        case "$(pm path dev.lemoyne.comfort 2>/dev/null)" in
            package:*) break ;;
        esac
    fi
    sleep 3
done
if [ -z "$BOOTCLASSPATH" ] && [ -f /init.environ.rc ]; then
    while read _k _n _v; do
        if [ "$_k" = export ] && [ "$_n" = BOOTCLASSPATH ] && [ -n "$_v" ]; then
            export BOOTCLASSPATH="$_v"
            break
        fi
    done < /init.environ.rc
fi
export CLASSPATH="$APK"
export ANDROID_ROOT=${ANDROID_ROOT:-/system}
export ANDROID_DATA="$DIR/run"
exec /system/bin/app_process /system/bin --nice-name=nyx.comfort.cabin dev.lemoyne.comfort.CabinDaemon standalone
