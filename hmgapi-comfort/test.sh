#!/bin/sh
# Off-car engine & package structure test for hmgapi-comfort using the HMG-API Mod SDK.
set -e
M=$(cd "$(dirname "$0")" && pwd)
B=${HMGAPI_MOD_BUILD:?set HMGAPI_MOD_BUILD to the built mod (the out dir of bin/build-mod.sh)}
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
R=$T/root
. "${HMGAPI_SDK:?set HMGAPI_SDK to the unpacked mod SDK}/test/lib.sh"

sh "$M/tools/unit/test.sh"

mkdir -p "$R/system" "$R/data/hmgapi/settings"
printf 'ro.board.platform=tcc803x\n' > "$R/props.txt"

check "built: Comfort.apk exists" yes "$(test -f "$B/app/Comfort.apk" && echo yes || echo no)"
DEX_STRINGS=$(unzip -p "$B/app/Comfort.apk" classes.dex | strings)
has "apk contains ComfortService" "Ldev/lemoyne/comfort/ComfortService;" "$DEX_STRINGS"
has "apk contains ComfortEngine" "Ldev/lemoyne/comfort/ComfortEngine;" "$DEX_STRINGS"
has "apk contains ComfortPolicy" "Ldev/lemoyne/comfort/ComfortPolicy;" "$DEX_STRINGS"
has "apk contains bounded DiagnosticFilter" "Ldev/lemoyne/comfort/DiagnosticFilter;" "$DEX_STRINGS"
for old in DiagnosticExport DiagnosticStore UsbMount; do
    check "apk omits private logging component $old" no "$(echo "$DEX_STRINGS" | grep -Fq "Ldev/lemoyne/comfort/$old;" && echo yes || echo no)"
done
check "no private USB storage permission" no "$(grep -q WRITE_EXTERNAL_STORAGE "$M/app/AndroidManifest.xml" && echo yes || echo no)"
has "apk contains gated DiagnosticLog" "Ldev/lemoyne/comfort/DiagnosticLog;" "$DEX_STRINGS"
check "HMG-API central log tag" HMG-API "$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["logs"]["tags"][0])' "$M/mod.json")"
check "Advanced no diagnostic or reset controls" no "$(grep -Eq 'Export diagnostic logs to USB|Reset temperature thresholds|Last scheduled check|Watchdog control|Diagnostic logging|Watchdog status' "$M/app/java/dev/lemoyne/comfort/MainActivity.java" && echo yes || echo no)"
check "diagnostic logging defaults off" False "$(python3 -c 'import json,sys; print(next(x["default"] for x in json.load(open(sys.argv[1]))["settings"] if x["key"]=="diagnostics_enabled"))' "$M/settings.json")"
check "only central diagnostic sink uses android Log" yes "$(python3 -c 'import pathlib,sys; p=pathlib.Path(sys.argv[1]); print("yes" if all("android.util.Log" not in f.read_text() for f in p.glob("*.java") if f.name!="DiagnosticLog.java") else "no")' "$M/app/java/dev/lemoyne/comfort")"
check "no OpenLink marker in APK" no "$(echo "$DEX_STRINGS" | grep -Fq '/dev/.openlink-bt' && echo yes || echo no)"
has "apk contains CabinDaemon" "Ldev/lemoyne/comfort/CabinDaemon;" "$DEX_STRINGS"
has "apk contains MainActivity" "Ldev/lemoyne/comfort/MainActivity;" "$DEX_STRINGS"
has "apk contains reusable AppTheme" "Ldev/lemoyne/comfort/AppTheme;" "$DEX_STRINGS"
has "apk contains KiaUi" "Ldev/lemoyne/comfort/KiaUi;" "$DEX_STRINGS"
has "apk contains KiaControls" "Ldev/lemoyne/comfort/KiaControls" "$DEX_STRINGS"
has "apk contains CabinDisplay" "Ldev/lemoyne/comfort/CabinDisplay;" "$DEX_STRINGS"
has "apk contains ComfortTheme" "Ldev/lemoyne/comfort/ComfortTheme;" "$DEX_STRINGS"
has "apk contains ComfortIcons" "Ldev/lemoyne/comfort/ComfortIcons;" "$DEX_STRINGS"
has "apk contains ComfortWidgets" "Ldev/lemoyne/comfort/ComfortWidgets;" "$DEX_STRINGS"
has "apk contains BootReceiver" "Ldev/lemoyne/comfort/BootReceiver;" "$DEX_STRINGS"
has "apk contains OccupantSignalProbe" "Ldev/lemoyne/comfort/OccupantSignalProbe;" "$DEX_STRINGS"
has "apk contains CabinPushBridge" "Ldev/lemoyne/comfort/CabinPushBridge;" "$DEX_STRINGS"
check "apk omits removed ComfortUsbExporter" no "$(echo "$DEX_STRINGS" | grep -q 'Ldev/lemoyne/comfort/ComfortUsbExporter;' && echo yes || echo no)"
check "manifest omits BOOT_COMPLETED broadcast wake" no "$(grep -q 'BOOT_COMPLETED' "$M/app/AndroidManifest.xml" && echo yes || echo no)"
has "apk bundles HmgApi client" "Lhmgapi/client/HmgApi;" "$DEX_STRINGS"
for forbidden in EmulatorBackend EmulatorVehicle EmulatorReceiver; do
    check "production APK excludes $forbidden" no "$(echo "$DEX_STRINGS" | grep -Fq "Ldev/lemoyne/comfort/$forbidden;" && echo yes || echo no)"
done
check "production manifest excludes emulator receiver" no "$(grep -Eq 'EmulatorReceiver|dev.lemoyne.comfort.emulator' "$M/app/AndroidManifest.xml" && echo yes || echo no)"

for ic in icon.png icon_night.png icon_disabled.png icon_disabled_night.png; do
    check "launcher tile $ic exists" yes "$(test -f "$M/icons/$ic" && echo yes || echo no)"
done

d=$(HMGAPI_NEMESIS_CONFLICTS=/dev/null python3 "$HMGAPI_SDK/bin/nemesis-meta.py" depends hmgapi.hmgapi-comfort 'hmgapi@>=1.0' --mod "$M/mod.json")
for dep in 'hmgapi@>=1.0' '!coldstart.heat' '!local.hkmc.factory82' '!comfort.gen5w' '!nyx.comfort.gen5w'; do
    has "Nemesis dependency/conflict $dep" "$dep" "$d"
done
has "APK contains standalone transport" "Ldev/lemoyne/comfort/StandaloneTransport;" "$DEX_STRINGS"
check "standalone omits startup dismissal" no "$(echo "$DEX_STRINGS" | grep -q 'hideConsentScreen' && echo yes || echo no)"

check "hmgapi-comfort attributed solely to lemoyneiv" "lemoyneiv" \
    "$(python3 -c 'import json,sys; print(",".join(json.load(open(sys.argv[1]))["authors"]))' "$M/mod.json")"

install_mod "$B"
cp -r "$M/icons" "$R/data/hmgapi/mods/hmgapi-comfort/"

eng plan
check "engine plan succeeds" 0 "$rc"
has "plan lists Comfort.apk" "dev.lemoyne.comfort (app/Comfort.apk)" "$out"
has "plan lists cabin telemetry daemon as system at android" "service  hmgapi-comfort/cabin as system, at android, restarted if it stops" "$out"
check "plan omits removed starter shell service" no "$(echo "$out" | grep -q 'hmgapi-comfort/starter' && echo yes || echo no)"
check "plan has zero problems" no "$(echo "$out" | grep -q '^problem ' && echo yes || echo no)"

eng apply
check "engine apply succeeds" 0 "$rc"
check "no legacy installer launch script staged" no "$(test -f "$B/open.sh" && echo yes || echo no)"
has "mod published as on" "1 of 1 mods on" "$out"
has "mod in public state.json" '"hmgapi-comfort"' "$(cat "$R/data/hmgapi/public/state.json")"
check "no separate Comfort USB folder registered" no "$(grep -q ComfortLogs "$R/data/hmgapi/state/usb.txt" 2>/dev/null && echo yes || echo no)"
check "no ComfortProbe USB folder registered in usb.txt" no "$(grep -q 'ComfortProbe' "$R/data/hmgapi/state/usb.txt" 2>/dev/null && echo yes || echo no)"
has "cabin daemon registered in services.txt at android" "hmgapi-comfort cabin system android yes jar app/Comfort.apk dev.lemoyne.comfort.CabinDaemon" "$(cat "$R/data/hmgapi/state/services.txt")"
check "no starter script registered in services.txt" no "$(grep -q 'hmgapi-comfort starter' "$R/data/hmgapi/state/services.txt" 2>/dev/null && echo yes || echo no)"
for cmd in seat_heat seat_vent wheel_heat; do
    has "$cmd in commands.txt" "hmgapi-comfort $cmd" "$(cat "$R/data/hmgapi/state/commands.txt")"
done
check "startup notice permission removed" no "$(grep -q 'hmgapi-comfort startup_notice' "$R/data/hmgapi/state/commands.txt" && echo yes || echo no)"
check "old startup daemon removed" no "$(echo "$DEX_STRINGS" | grep -q 'Ldev/lemoyne/comfort/WelcomeDaemon;' && echo yes || echo no)"
check "old startup tracker removed" no "$(echo "$DEX_STRINGS" | grep -q 'ComfortPolicy\$WelcomeTracker' && echo yes || echo no)"
check "startup settings absent from schema" no "$(grep -Eq 'welcome_dismiss|welcome_delay_ms' "$M/settings.json" && echo yes || echo no)"
for sig in hv.ready gear.park charging outside_temp_f outside_temp wheel_heat seat_state.driver; do
    has "$sig in vehicle.txt" "hmgapi-comfort $sig" "$(cat "$R/data/hmgapi/state/vehicle.txt")"
done

printf '{"heat_high_f":28,"passenger_policy":"match","passenger_auto_detect":false,"vent_enabled":false}\n' > "$R/data/hmgapi/settings/hmgapi-comfort.json"
eng apply
check "setting override applies cleanly" 0 "$rc"
has "public state reflects passenger_policy match" '"match"' "$(cat "$R/data/hmgapi/public/state.json")"
has "public state exposes passenger_auto_detect setting" '"passenger_auto_detect"' "$(cat "$R/data/hmgapi/public/state.json")"
check "legacy settings inherit diagnostics off and watchdog off" yes "$(python3 -c 'import json,sys; s=json.load(open(sys.argv[1]))["mods"]["hmgapi-comfort"]["settings"]; print("yes" if s["diagnostics_enabled"] is False and s["watchdog_enabled"] is False and s["watchdog_override"] is False and s["heat_high_f"]==28 and s["app_theme"]=="kia" else "no")' "$R/data/hmgapi/public/state.json")"

printf '{"diagnostics_enabled":true,"watchdog_enabled":true,"watchdog_minutes":7,"watchdog_override":true,"heat_high_f":28,"app_theme":"genesis"}' > "$R/data/hmgapi/settings/hmgapi-comfort.json"
eng apply
check "explicit opt-in settings apply" 0 "$rc"
check "published opt-in is Boolean true" yes "$(python3 -c 'import json,sys; s=json.load(open(sys.argv[1]))["mods"]["hmgapi-comfort"]["settings"]; print("yes" if s["diagnostics_enabled"] is True and s["watchdog_enabled"] is True and s["watchdog_minutes"]==7 and s["watchdog_override"] is True and s["app_theme"]=="genesis" else "no")' "$R/data/hmgapi/public/state.json")"

printf '{"diagnostics_enabled":false,"watchdog_enabled":false,"watchdog_override":false,"heat_high_f":28}' > "$R/data/hmgapi/settings/hmgapi-comfort.json"
eng apply
check "explicit opt-out settings apply" 0 "$rc"
check "published opt-out is Boolean false" yes "$(python3 -c 'import json,sys; s=json.load(open(sys.argv[1]))["mods"]["hmgapi-comfort"]["settings"]; print("yes" if s["diagnostics_enabled"] is False and s["watchdog_enabled"] is False and s["watchdog_override"] is False and s["heat_high_f"]==28 else "no")' "$R/data/hmgapi/public/state.json")"


eng remove hmgapi-comfort
check "engine remove succeeds" 0 "$rc"
eng apply
check "apply after remove succeeds" 0 "$rc"
exit "$fail"
