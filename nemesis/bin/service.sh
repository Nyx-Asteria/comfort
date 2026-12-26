#!/system/bin/sh
# Nemesis svcmgr owns restart, not a redundant shell restart loop.
set -e
DIR=$(cd "${0%/*}/.." && pwd)
[ -f "$DIR/standalone/enabled" ] || exit 0
[ ! -x /system/bin/hmgapid ] || exit 0
APK="$DIR/app/Comfort.apk"
[ -f "$APK" ]
while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 2; done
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
