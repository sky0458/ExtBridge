package com.extbridge.daemon.repo;

/** State and effects of the existing privileged output implementation. No new capability. */
public interface LegacyProjectionRepository {
    boolean mirrorMode();
    boolean desktopPresent();
    boolean mirrorPresent();
    boolean sidePresent();
    boolean rootPresent();
    boolean stockFallback();
    boolean forceRebuild();
    void clearForceRebuild();
    void clearSideAttempt();
    int sideMode();
    boolean sideAttempted();
    int lastSideAttemptMode();
    int externalId();
    int sideId();
    int lastPushedId();
    void markPushedId(int id);
    boolean helperBinderAlive();
    void cleanup();
    void attachMirror(int id);
    void attachDesktop(int id);
    boolean updateMirrorGeometry();
    boolean reassert();
    void failAttach(String reason);
    void rescueSideTasks(int sideId);
    void applySurfaceTransform();
    void notifyHelper();
    void pushBinder();
    void checkInput();
    void enforceRunningTasks();
}
