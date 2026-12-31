#!/usr/bin/env bash
# Print fixed build facts only. No upload, release, signing, installation or device connection.
set -euo pipefail
cd "$(dirname "$0")/.."
apk=$(find helper/build/outputs/apk/release -name '*-unsigned.apk' -print -quit)
fixture=build/presentation-fixture/fixture-unsigned.apk
jar=helper/assets/extbridge.jar
test -n "$apk"
tools="${ANDROID_HOME:?}/build-tools/37.0.0"
echo "SOURCE_SHA=$(git rev-parse HEAD)"
echo "CI_SHA=${GITHUB_SHA:-local} CI_RUN=${GITHUB_RUN_ID:-local} CI_JOB=${GITHUB_JOB:-local}"
java -version 2>&1
echo "JAVAC=$(javac -version 2>&1)"
echo "ANDROID_PLATFORM=$(grep '^Pkg.Revision' "$ANDROID_HOME/platforms/android-37.0/source.properties")"
echo "ANDROID_BUILD_TOOLS=$(grep '^Pkg.Revision' "$tools/source.properties")"
grep 'distributionUrl=' gradle/wrapper/gradle-wrapper.properties
for path in "$apk" "$fixture" "$jar"; do
    test -s "$path"
    printf 'BYTES %s %s\n' "$(stat -c %s "$path")" "$path"
    sha256sum "$path"
done
"$tools/aapt2" dump badging "$apk" | grep -E 'package:|launchable-activity:'
"$tools/aapt2" dump badging "$fixture" | grep -E 'package:|launchable-activity:'
cmp <(unzip -p "$apk" assets/extbridge.jar) "$jar"
echo "EMBEDDED_JAR_BYTE_IDENTICAL=yes"
for path in "$apk" "$fixture"; do
    if "$tools/apksigner" verify "$path"; then echo "Unexpected signed validation artifact: $path" >&2;exit 1;fi
    echo "UNSIGNED_VALIDATION_ARTIFACT=$path"
done
set +e
python3 scripts/audit-full-architecture.py --require-full > build/strict-source-evidence.log 2>&1; source_status=$?
python3 scripts/audit-compiled-architecture.py --require-full > build/strict-compiled-evidence.log 2>&1; compiled_status=$?
set -e
cat build/strict-source-evidence.log
cat build/strict-compiled-evidence.log
echo "STRICT_SOURCE_EXIT=$source_status"
echo "STRICT_COMPILED_EXIT=$compiled_status"
# Distinguish inventoried debt from script/runtime error. The branch remains incomplete
# while either strict gate reports debt; do not label the ordinary build green as B04 full pass.
case "$source_status" in
  0) grep '^FULL ARCHITECTURE SOURCE CHECK PASSED:' build/strict-source-evidence.log ;;
  1) grep '^FULL ARCHITECTURE INCOMPLETE:' build/strict-source-evidence.log ;;
  *) exit 1 ;;
esac
case "$compiled_status" in
  0) grep '^COMPILED ARCHITECTURE TYPE CHECK PASSED:' build/strict-compiled-evidence.log ;;
  1) grep '^COMPILED ARCHITECTURE INCOMPLETE:' build/strict-compiled-evidence.log ;;
  *) exit 1 ;;
esac
if [ "$source_status" -eq 0 ] && [ "$compiled_status" -eq 0 ]; then echo 'B04_STRICT_STATUS=PASS'
else echo 'B04_STRICT_STATUS=INCOMPLETE';fi
