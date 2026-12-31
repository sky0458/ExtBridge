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
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" \
    $(find bridge/src/com/extbridge/daemon/{domain,repo,service,model} -name '*.java' ! -path '*/repo/manager/*') \
    "$helper/model/LegacyPollTypes.java" "$helper/repo/LegacyPollRepository.java" \
    "$helper/domain/LegacyPollDomain.java" "$helper/service/LegacyPollService.java" \
    "$helper/model/MirrorOptions.java" "$helper/domain/MirrorPreferencesDomain.java" "$helper/repo/MirrorPreferencesRepository.java" "$helper/service/MirrorPreferencesService.java" tests/LegacyRulesTest.java
java -cp "$out" LegacyRulesTest
python3 scripts/check-architecture.py
