#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
out=build/policy-tests
mkdir -p "$out"
helper=helper/src/com/extbridge/helper/sky0458
javac --release 11 -encoding UTF-8 -d "$out" \
    $(find common/src/com/extbridge/common/{model,domain,service} -name '*.java') \
    common/src/com/extbridge/common/repo/ScreenRepository.java \
    common/src/com/extbridge/common/repo/manager/OwnedDisplays.java \
    "$helper/model/DisplayChoices.java" "$helper/repo/DisplayControlRepository.java" \
    "$helper/domain/OutputDomain.java" "$helper/service/OutputService.java" tests/DisplayPolicyTest.java
java -cp "$out" DisplayPolicyTest
python3 scripts/check-architecture.py
