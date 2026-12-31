package com.extbridge.helper.sky0458.controller.ui;
import com.extbridge.helper.sky0458.model.*;
import java.util.List;
/** UI render effect port for the existing overlay domain; supplied at composition. */
public interface LegacyOverlayEffects {
    boolean destroyed();
    void cache(LegacyStatusRecord status,LegacySystemRecord system,LegacyTelemetryRecord telemetry);
    void notifyStatus(LegacyStatusRecord status);
    boolean accessibilityRunning();
    boolean canDrawOverlays();
    boolean blackoutActive();
    void disableBlackout();
    void detachDesktop();
    MirrorSideConfig requestedMirror(LegacyStatusRecord status,boolean a11y);
    MirrorSideConfig attachedMirror();
    void attachMirror(LegacyStatusRecord status,MirrorSideConfig config);
    void refreshMirror(LegacyStatusRecord status);
    void syncMirrorEdge(LegacyStatusRecord status);
    void detachMirrorEdge();
    void detachMirror();
    int attachedDesktopId();
    boolean observedAccessibility();
    int overlayDpi();
    int overlayWidth();
    int overlayHeight();
    void attachDesktop(LegacyStatusRecord status);
    void resizeDesktop(LegacyStatusRecord status);
    boolean inLauncherHost();
    void setLauncherHome(boolean value);
    void refreshDesktopControls(LegacyStatusRecord status,List<LegacyTaskRecord> tasks);
}
