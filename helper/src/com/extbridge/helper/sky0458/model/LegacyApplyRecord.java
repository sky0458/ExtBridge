package com.extbridge.helper.sky0458.model;

public class LegacyApplyRecord {
    public boolean ok;
    public int physResult; // 0=ok/unchanged, 1=switched, -1=edid unsupported, -2=invoke failed, -3=system locked physical mode
    public int physW;
    public int physH;
    public float physFps;
}
