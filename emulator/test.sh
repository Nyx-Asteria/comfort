#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
P=hmgapi-comfort/app/java/dev/lemoyne/comfort
javac --release 8 -d "$T" "$P/AppTheme.java" "$P/ComfortConfig.java" "$P/ComfortPolicy.java" "$P/OccupantSignalProbe.java" emulator/java/dev/lemoyne/comfort/EmulatorVehicle.java emulator/EmulatorVehicleTest.java emulator/ClimateCoexistenceTest.java
java -cp "$T" dev.lemoyne.comfort.EmulatorVehicleTest
java -cp "$T" dev.lemoyne.comfort.ClimateCoexistenceTest
