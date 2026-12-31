#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
out=build/policy-tests
rm -rf "$out"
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
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" tests/TaskAuthorityTest.java
java -cp "$out" TaskAuthorityTest
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" \
    "$helper/model/ActivationState.java" "$helper/model/PairingInput.java" "$helper/model/LegacyStatusRecord.java" \
    "$helper/domain/ActivationAttemptDomain.java" "$helper/domain/PairingInputDomain.java" "$helper/domain/LocalActivationDomain.java" \
    "$helper/service/ActivationRunService.java" "$helper/service/LocalActivationService.java" "$helper/repo/LocalAddressesRepository.java" \
    "$helper/repo/manager/activation/BootstrapCommands.java" "$helper/repo/manager/OwnedConnection.java" "$helper/repo/manager/LegacyStatusCodec.java"
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" \
    "$helper/model/DiscoveryEndpoints.java" "$helper/repo/DiscoveryRepository.java" "$helper/domain/DiscoveryDomain.java" "$helper/service/DiscoveryService.java" \
    "$helper/model/ActivationPreferenceFlag.java" "$helper/repo/ActivationPreferences.java" "$helper/domain/ActivationPreferencesDomain.java" "$helper/service/ActivationPreferencesService.java" tests/ActivationIpcTest.java
java -cp "$out" ActivationIpcTest
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" \
    "$helper/model/ArtifactBytes.java" "$helper/model/DiscoveryEndpoints.java" "$helper/model/ActivationProgress.java" "$helper/model/ActivationCommandResult.java" \
    "$helper/repo/WirelessActivationRepository.java" "$helper/repo/PrivilegedActivationRepository.java" \
    "$helper/domain/WirelessActivationDomain.java" "$helper/domain/PrivilegedActivationDomain.java" "$helper/service/ActivationFlowService.java" tests/ActivationFlowTest.java
java -cp "$out" ActivationFlowTest
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" \
    bridge/src/com/extbridge/daemon/controller/LegacyInputWireCodec.java tests/LegacyInputWireTest.java \
    bridge/src/com/extbridge/daemon/controller/LegacyOutputWireCodec.java tests/LegacyOutputWireTest.java \
    bridge/src/com/extbridge/daemon/controller/LegacyTaskWireCodec.java tests/LegacyTaskWireTest.java \
    bridge/src/com/extbridge/daemon/controller/LegacySystemWireCodec.java bridge/src/com/extbridge/daemon/controller/LegacyGraphicsWireCodec.java tests/LegacySystemGraphicsWireTest.java
java -cp "$out" LegacyInputWireTest
java -cp "$out" LegacyOutputWireTest
java -cp "$out" LegacyTaskWireTest
java -cp "$out" LegacySystemGraphicsWireTest
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" tests/LegacyProjectionTest.java tests/LegacyRestoreTest.java
java -cp "$out" LegacyProjectionTest
java -cp "$out" LegacyRestoreTest
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" \
    "$helper/model/LegacyTaskRecord.java" "$helper/model/LegacySystemRecord.java" "$helper/model/LegacyTelemetryRecord.java" \
    "$helper/model/MirrorSideConfig.java" "$helper/repo/LegacyOverlayRepository.java" \
    "$helper/domain/LegacyOverlayDomain.java" "$helper/domain/DockAutoHideDomain.java" "$helper/service/LegacyOverlayService.java" \
    "$helper/repo/UiThemePreferences.java" "$helper/domain/UiThemeDomain.java" "$helper/service/UiThemeService.java" tests/LegacyOverlayTest.java
java -cp "$out" LegacyOverlayTest
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" \
    "$helper/model/CapturedDelta.java" "$helper/model/CapturedMotionSettings.java" "$helper/repo/CapturedInputRepository.java" \
    "$helper/domain/CapturedMotionDomain.java" "$helper/service/CapturedInputService.java" tests/CapturedInputTest.java
java -cp "$out" CapturedInputTest
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" tests/PeerTrustTest.java
java -cp "$out" PeerTrustTest
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" \
    "$helper/model/LocalMetricsFacts.java" "$helper/model/LocalMetricsSnapshot.java" "$helper/repo/LocalMetricsRepository.java" \
    "$helper/domain/LocalMetricsDomain.java" "$helper/service/LocalMetricsService.java" \
    "$helper/repo/BlackoutRepository.java" "$helper/domain/BlackoutDomain.java" "$helper/service/BlackoutService.java" tests/LocalMetricsBlackoutTest.java
java -cp "$out" LocalMetricsBlackoutTest
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" \
    "$helper/model/LegacyApplyRecord.java" "$helper/model/LegacySplitRecord.java" "$helper/model/LegacySnapshotRecord.java" \
    "$helper/repo/LegacyClientRepository.java" "$helper/domain/LegacyClientDomain.java" "$helper/service/LegacyClientService.java" tests/LegacyClientRouteTest.java
java -cp "$out" LegacyClientRouteTest
# Compile actual Android input repository against explicitly isolated host stubs.
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" \
    $(find tests/input-adapter-fixture -name '*.java') bridge/src/com/extbridge/daemon/repo/manager/AndroidInputEventRepository.java tests/InputTargetAdapterTest.java
java -cp "$out" InputTargetAdapterTest
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" "$helper/repo/ShizukuAccessRepository.java" "$helper/domain/ShizukuAccessDomain.java" "$helper/service/ShizukuAccessService.java" tests/ActivationAccessTest.java
java -cp "$out" ActivationAccessTest
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" "$helper/model/ProviderReply.java" "$helper/model/BridgeRuntimeHooks.java" "$helper/repo/ProviderCommandRepository.java" "$helper/repo/BridgeRuntimeRepository.java" "$helper/repo/PairNotificationRepository.java" "$helper/domain/ProviderCommandDomain.java" "$helper/domain/BridgeRuntimeDomain.java" "$helper/domain/NavigationDomain.java" "$helper/domain/PairNotificationDomain.java" "$helper/service/ProviderCommandService.java" "$helper/service/BridgeRuntimeService.java" "$helper/service/NavigationService.java" "$helper/service/PairNotificationService.java" tests/HelperEntrypointTest.java
java -cp "$out" HelperEntrypointTest
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" "$helper/repo/SideCaptureRepository.java" "$helper/domain/SideCaptureDomain.java" "$helper/service/SideCaptureService.java" tests/SideCaptureTest.java
java -cp "$out" SideCaptureTest
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" "$helper/repo/BridgeExitRepository.java" "$helper/repo/DockControlRepository.java" "$helper/repo/ControlCommandRepository.java" "$helper/domain/BridgeExitDomain.java" "$helper/domain/DockControlDomain.java" "$helper/domain/ControlCommandDomain.java" "$helper/service/BridgeExitService.java" "$helper/service/DockControlService.java" "$helper/service/ControlCommandService.java" tests/ControlExitTest.java
java -cp "$out" ControlExitTest
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" "$helper/model/MirrorWingState.java" "$helper/model/MirrorWingSource.java" "$helper/model/MirrorSideTheme.java" "$helper/repo/MirrorSideRepository.java" "$helper/domain/MirrorSideDomain.java" "$helper/service/MirrorSideService.java" tests/MirrorSideTest.java
java -cp "$out" MirrorSideTest
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" "$helper/model/TouchpadTextKind.java" "$helper/model/TouchpadGestureResult.java" "$helper/repo/TouchpadRepository.java" "$helper/domain/TouchpadDomain.java" "$helper/domain/TouchpadQueueDomain.java" "$helper/domain/TouchpadGestureDomain.java" "$helper/service/TouchpadService.java" "$helper/service/TouchpadInputSession.java" "$helper/service/TouchpadGestureService.java" tests/TouchpadPolicyTest.java
java -cp "$out" TouchpadPolicyTest
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" "$helper/model/LauncherApp.java" "$helper/model/LauncherLayout.java" "$helper/model/LauncherHostState.java" "$helper/repo/LauncherRepository.java" "$helper/domain/LauncherDomain.java" "$helper/domain/LauncherHostDomain.java" "$helper/service/LauncherService.java" "$helper/service/LauncherHostService.java" tests/LauncherPolicyTest.java
java -cp "$out" LauncherPolicyTest
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" "$helper/model/MonitorRecommendation.java" "$helper/model/OnboardingFlag.java" "$helper/protocol/ManifestComponents.java" "$helper/model/AppRuleFact.java" "$helper/model/WidgetCatalogItem.java" "$helper/model/WidgetAllocation.java" "$helper/model/WidgetPending.java" "$helper/repo/OnboardingPreferencesRepository.java" "$helper/repo/CorePermissionsRepository.java" "$helper/repo/MirrorWidgetEffectsRepository.java" "$helper/repo/AppRulesRepository.java" "$helper/repo/WidgetCatalogRepository.java" "$helper/domain/MonitorRecommendationDomain.java" "$helper/domain/OnboardingDomain.java" "$helper/domain/MirrorWidgetEffectsDomain.java" "$helper/domain/AppRulesDomain.java" "$helper/domain/WidgetCatalogDomain.java" "$helper/domain/WidgetPendingDomain.java" "$helper/service/MonitorRecommendationService.java" "$helper/service/OnboardingService.java" "$helper/service/MirrorSettingsService.java" "$helper/service/AppRulesService.java" "$helper/service/WidgetCatalogService.java" "$helper/service/WidgetPendingService.java" tests/MainConsolePolicyTest.java
java -cp "$out" MainConsolePolicyTest
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" "$helper/repo/ActivationUtilityRepository.java" "$helper/repo/ActivationUiRepository.java" "$helper/domain/ActivationUtilityDomain.java" "$helper/domain/ActivationUiDomain.java" "$helper/service/ActivationUtilityService.java" "$helper/service/ActivationFacadeService.java" tests/ActivationFacadeTest.java
java -cp "$out" ActivationFacadeTest
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" "$helper/model/RightClickDecision.java" "$helper/model/DockAutoHideAction.java" "$helper/repo/LocalAudioRepository.java" "$helper/repo/PackagePresentationRepository.java" "$helper/domain/LocalAudioDomain.java" "$helper/domain/PomodoroDomain.java" "$helper/domain/PackagePresentationDomain.java" "$helper/domain/RightClickDomain.java" "$helper/service/LocalAudioService.java" "$helper/service/PomodoroService.java" "$helper/service/PackagePresentationService.java" "$helper/service/RightClickService.java" "$helper/service/DockAutoHideService.java" tests/OverlayComponentPolicyTest.java
java -cp "$out" OverlayComponentPolicyTest
python3 scripts/check-manifest-entrypoints.py
python3 scripts/check-architecture.py
python3 scripts/audit-full-architecture.py --require-full
python3 scripts/check-helper-wire.py
python3 scripts/check-helper-transport.py
python3 scripts/check-surface-transport.py
python3 scripts/check-wallpaper-transport.py
python3 scripts/check-projection-resource-owner.py
python3 scripts/check-helper-view-owners.py
python3 scripts/check-projection-create-owner.py
python3 scripts/check-projection-transforms.py
python3 scripts/check-input-target-safety.py
python3 scripts/check-task-authority.py
python3 scripts/check-side-capture.py
python3 scripts/check-control-entry.py
python3 scripts/check-mirror-side.py
python3 scripts/check-touchpad.py
python3 scripts/check-launcher-entry.py
python3 scripts/check-main-console.py
python3 scripts/check-sidebar-owner.py
python3 scripts/check-desktop-transition-owner.py
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" tests/SystemRuntimePolicyTest.java
java -cp "$out" SystemRuntimePolicyTest
python3 scripts/check-system-runtime.py
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" tests/TaskWindowSplitTest.java
java -cp "$out" TaskWindowSplitTest
python3 scripts/check-task-window-split.py
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" tests/PointerMotionPolicyTest.java
java -cp "$out" PointerMotionPolicyTest
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" tests/InputRoutingPolicyTest.java
java -cp "$out" InputRoutingPolicyTest
python3 scripts/check-pointer-routing.py
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" tests/AppCompatCursorPolicyTest.java
java -cp "$out" AppCompatCursorPolicyTest
python3 scripts/check-compat-cursor-owner.py
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" tests/ProjectionConfigPolicyTest.java
java -cp "$out" ProjectionConfigPolicyTest
python3 scripts/check-projection-config-owner.py
mkdir -p "$out/binder-entry"
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out/binder-entry" \
    $(find tests/binder-entry-fixture -name '*.java') bridge/src/com/extbridge/daemon/controller/DaemonBinderEntry.java tests/DaemonBinderEntryTest.java
java -cp "$out/binder-entry:$out" DaemonBinderEntryTest
python3 scripts/check-daemon-entry-owner.py
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" bridge/src/com/extbridge/daemon/repo/manager/AndroidKeyboardEvents.java tests/KeyboardAdapterTest.java
java -cp "$out" KeyboardAdapterTest
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" tests/TaskActionPolicyTest.java
java -cp "$out" TaskActionPolicyTest
python3 scripts/check-task-keyboard-owner.py
javac --release 11 -encoding UTF-8 -cp "$out" -d "$out" tests/ProjectionRuntimePolicyTest.java
java -cp "$out" ProjectionRuntimePolicyTest
python3 scripts/check-projection-runtime-owner.py
