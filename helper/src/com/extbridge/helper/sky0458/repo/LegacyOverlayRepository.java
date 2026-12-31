package com.extbridge.helper.sky0458.repo;

import com.extbridge.helper.sky0458.model.*;
import java.util.List;
/** Main-thread legacy overlay state/effects. No Android window in domain. */
public interface LegacyOverlayRepository<S extends LegacyStatusRecord,T extends LegacyTaskRecord,Y extends LegacySystemRecord,M extends LegacyTelemetryRecord> {
    boolean destroyed();
    void cache(S status,Y system,M telemetry);
    void notifyStatus(S status);
    boolean accessibilityRunning();
    boolean canDrawOverlays();
    boolean blackoutActive();
    void disableBlackout();
    void detachDesktop();
    MirrorSideConfig requestedMirror(S status,boolean a11y);
    MirrorSideConfig attachedMirror();
    void attachMirror(S status,MirrorSideConfig config);
    void refreshMirror(S status);
    void syncMirrorEdge(S status);
    void detachMirrorEdge();
    void detachMirror();
    int attachedDesktopId();
    boolean observedAccessibility();
    int overlayDpi();
    int overlayWidth();
    int overlayHeight();
    void attachDesktop(S status);
    void resizeDesktop(S status);
    boolean inLauncherHost();
    void setLauncherHome(boolean value);
    void refreshDesktopControls(S status,List<T> tasks);
}
