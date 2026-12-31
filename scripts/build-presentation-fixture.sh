#!/usr/bin/env bash
# Build only: no installation or signing. Test-only app not part of production :helper.
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_HOME:?Set API37 SDK}"
: "${JAVA_HOME:?Set JDK21}"
export PATH="$JAVA_HOME/bin:$PATH"
sdk="$ANDROID_HOME/platforms/android-37.0/android.jar"
tools="$ANDROID_HOME/build-tools/37.0.0"
out=build/presentation-fixture
mkdir -p "$out/classes" "$out/dex"
javac --release 11 -encoding UTF-8 -cp "$sdk" -d "$out/classes" $(find tests/presentation-fixture/src -name '*.java')
"$tools/d8" --lib "$sdk" --min-api 30 --output "$out/dex" $(find "$out/classes" -name '*.class')
"$tools/aapt2" link -o "$out/fixture-unsigned.apk" -I "$sdk" --manifest tests/presentation-fixture/AndroidManifest.xml
python3 - <<'PY'
from pathlib import Path
import zipfile
o=Path('build/presentation-fixture')
with zipfile.ZipFile(o/'fixture-unsigned.apk','a',compression=zipfile.ZIP_DEFLATED) as z:
    z.write(o/'dex/classes.dex','classes.dex')
PY
"$tools/aapt2" dump badging "$out/fixture-unsigned.apk" | grep -E 'package:|launchable-activity:'
