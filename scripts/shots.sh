#!/usr/bin/env bash
# Renders every screenshot test on the JVM (Robolectric + Roborazzi) into
# app/screenshots/*.png. No device or emulator needed.
# Usage: scripts/shots.sh            record new screenshots
#        scripts/shots.sh verify     fail if a screen changed
set -euo pipefail
cd "$(dirname "$0")/.."
export ANDROID_HOME="${ANDROID_HOME:-/opt/android-sdk}"
mode="${1:-record}"
./gradlew -q :app:testDebugUnitTest "-Proborazzi.test.$mode=true"
ls -1 app/screenshots/*.png
