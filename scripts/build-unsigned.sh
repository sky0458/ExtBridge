#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_HOME:?Set ANDROID_HOME to official SDK}"
: "${JAVA_HOME:?Set JAVA_HOME to JDK 21}"
export PATH="$JAVA_HOME/bin:$PATH"
platform="$ANDROID_HOME/platforms/android-37.0/android.jar"
tools="$ANDROID_HOME/build-tools/37.0.0"
test -f "$platform" && test -x "$tools/d8"
# Verification build must not read signing secrets.
if [[ -n "${EXTBRIDGE_KEYSTORE:-}" || -n "${EXTBRIDGE_FORK_CERT_SHA256:-}" || -e exthelper-sky0458.p12 ]]; then
    echo "This is an unsigned verification-only build; remove signing configuration." >&2; exit 2
fi
python3 scripts/generate-identity.py
rm -rf build/bridge_classes
mkdir -p build/bridge_classes helper/assets
mapfile -d '' sources < <(find bridge/src common/src build/generated/identity -name '*.java' -print0)
javac -encoding UTF-8 --release 11 -cp "$platform" -d build/bridge_classes "${sources[@]}"
mapfile -d '' classes < <(find build/bridge_classes -name '*.class' -print0)
"$tools/d8" --lib "$platform" --min-api 30 --output helper/assets/extbridge.jar "${classes[@]}"
python3 scripts/stamp-daemon.py
bash gradlew --no-daemon --console=plain :helper:assembleRelease -PallowUnsignedRelease=true
