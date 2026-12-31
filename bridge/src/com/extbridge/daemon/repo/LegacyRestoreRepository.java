package com.extbridge.daemon.repo;

/** Existing platform restore effects. Caller holds the display lease lock. */
public interface LegacyRestoreRepository {
    boolean shuttingDown();
    boolean cleanupDoneOnShutdown();
    void markCleanupDoneOnShutdown();
    void invalidateProjection();
    void unregisterMirrorListener();
    boolean externalUnplugged();
    void clearSideAttempt();
    boolean brightnessRestorePending();
    void restoreBrightness();
    boolean oldGestureTargetValid();
    void releaseOldGesture();
    void clearGestureLocally();
    void stopMirrorCursor();
    void unbindInput();
    int externalId();
    int desktopId();
    void unbindWindowManager(boolean unbind,int previousExtId);
    void releaseVirtuals();
    void releaseQueues();
    void releaseSurfaces();
    void releaseLayers();
    void clearProjectionState();
    boolean mirrorMode();
    boolean splitActive();
    void exitSplitAndRestore();
    void clearSplitState();
    void restoreGlobalFullscreen();
    void resetAppCompat();
}
