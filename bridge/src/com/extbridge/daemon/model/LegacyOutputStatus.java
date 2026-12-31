package com.extbridge.daemon.model;

/** Legacy status snapshot, units are exactly wire values (fps * 100). */
public final class LegacyOutputStatus {
    public int extId,vdId,physW,physH,physFpsX100,virtW,virtH,virtDpi,virtFpsX100,inputMode,cursorX,cursorY,lastInputCount;
    public String modesSummary,renderMode;
    public int mirrorMode,fullscreenPolicy,rotation,lastInjectStatus,splitActive,splitRatioPct;
    public String slot0,slot1;
    public int sideMode,sideId,d0W,d0H,mirX,mirY,mirW,mirH;
}
