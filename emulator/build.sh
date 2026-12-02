#!/bin/bash
# Standalone Android APK. This never stages a HMG-API mod or uses production signing keys.
set -euo pipefail
cd "$(dirname "$0")/.."
SDK=${ANDROID_HOME:-${ANDROID_SDK_ROOT:?Set ANDROID_HOME}}
BT="$SDK/build-tools/35.0.0"
ANDROID_JAR="$SDK/platforms/android-19/android.jar"
test -f "$ANDROID_JAR"
W="$PWD/out/emulator-work"
O="$PWD/out/emulator"
rm -rf "$W" "$O"
mkdir -p "$W/classes" "$W/gen" "$W/dex" "$O"
P=hmgapi-comfort/app/java/dev/lemoyne/comfort
E=emulator/java/dev/lemoyne/comfort
# Strict allowlist: compile the actual UI, config and pure policy, not production backend components.
shared=(MainActivity AppTheme KiaUi KiaControls CabinDisplay ComfortTheme ComfortWidgets ComfortIcons ComfortConfig ComfortSettingsJson ComfortPolicy OccupantSignalProbe ComfortUiBackend)
files=()
for name in "${shared[@]}"; do files+=("$P/$name.java"); done
"$BT/aapt2" compile --dir hmgapi-comfort/app/res -o "$W/res.zip"
"$BT/aapt2" link -I "$ANDROID_JAR" --manifest emulator/AndroidManifest.xml --java "$W/gen" -o "$W/base.apk" "$W/res.zip"
javac --release 8 -Xlint:-options -cp "$ANDROID_JAR" -d "$W/classes" "${files[@]}" "$E/"*.java $(find "$W/gen" -name '*.java')
jar cf "$W/classes.jar" -C "$W/classes" .
"$BT/d8" --min-api 19 --lib "$ANDROID_JAR" --output "$W/dex" "$W/classes.jar"
cp "$W/base.apk" "$W/unsigned.apk"
(cd "$W/dex" && zip -q -X "$W/unsigned.apk" classes*.dex)
"$BT/zipalign" -f 4 "$W/unsigned.apk" "$W/aligned.apk"
# Separate disposable emulator certificate, never owner credentials.
KEY="$W/emulator.p12"
keytool -genkeypair -keystore "$KEY" -storetype PKCS12 -storepass emulator-test -keypass emulator-test \
    -alias emulator -keyalg RSA -keysize 2048 -validity 3650 -dname "CN=Comfort Emulator ONLY" >/dev/null 2>&1
"$BT/apksigner" sign --ks "$KEY" --ks-pass pass:emulator-test --min-sdk-version 19 \
    --v1-signing-enabled true --v2-signing-enabled false --v3-signing-enabled false \
    --out "$O/Comfort-Emulator.apk" "$W/aligned.apk"
"$BT/apksigner" verify --min-sdk-version 19 --verbose "$O/Comfort-Emulator.apk"
"$BT/aapt" dump badging "$O/Comfort-Emulator.apk" > "$W/badging"
grep -F "package: name='dev.lemoyne.comfort.emulator'" "$W/badging"
grep -F "launchable-activity: name='dev.lemoyne.comfort.MainActivity'" "$W/badging"
"$BT/aapt" dump xmltree "$O/Comfort-Emulator.apk" AndroidManifest.xml > "$W/manifest"
unzip -p "$O/Comfort-Emulator.apk" 'classes*.dex' | strings > "$W/dex-strings"
for banned in 'Lhmgapi/client/HmgApi;' 'Ldev/lemoyne/comfort/ComfortEngine;' 'Ldev/lemoyne/comfort/ComfortService;' 'Ldev/lemoyne/comfort/DiagnosticExport;' 'Ldev/lemoyne/comfort/UsbMount;' 'Ldev/lemoyne/comfort/DiagnosticStore;' 'Ldev/lemoyne/comfort/DiagnosticLog;' 'Ldev/lemoyne/comfort/CabinDaemon;' 'Ldev/lemoyne/comfort/CabinPushBridge;' 'Ldev/lemoyne/comfort/ThresholdProvider;' 'Ldev/lemoyne/comfort/BootReceiver;'; do
    if grep -Fq "$banned" "$W/dex-strings"; then echo "Production-only class in emulator: $banned"; exit 1; fi
done
for required in 'Ldev/lemoyne/comfort/EmulatorBackend;' 'Ldev/lemoyne/comfort/EmulatorReceiver;' 'Ldev/lemoyne/comfort/MainActivity;' 'Ldev/lemoyne/comfort/KiaControls'; do
    grep -Fq "$required" "$W/dex-strings"
done
grep -Fq 'dev.lemoyne.comfort.EmulatorReceiver' "$W/manifest"
if grep -Eq 'android.permission.INTERNET|E: service|E: provider|ComfortService|CabinDaemon|BootReceiver' "$W/manifest"; then echo "Unexpected production manifest component"; exit 1; fi
rm -f "$KEY"
(cd "$O" && sha256sum Comfort-Emulator.apk > SHA256SUMS)
