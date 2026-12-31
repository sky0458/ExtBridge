package com.extbridge.daemon.repo;

import com.extbridge.daemon.model.LegacyOutputStatus;
public interface LegacyOutputCommands {
    LegacyOutputStatus status();
    boolean applyConfig(int width,int height,int dpi,int fpsX100,int physicalMode,int rotation);
    int lastPhysicalResult();
    int physicalWidth();
    int physicalHeight();
    int physicalFpsX100();
    void rebuild();
    void setMirrorMode(int request);
    int mirrorMode();
    void setFullscreenPolicy(int request);
    int fullscreenPolicy();
    int setRotation(int request);
    void setSideMode(int request);
    int sideMode();
    void beginShutdown();
    void scheduleExit();
}
