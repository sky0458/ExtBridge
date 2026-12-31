package com.extbridge.daemon.model;

public final class BrightnessRecord {
    public final int mode,level,appliedLevel;
    public final float fraction;
    public BrightnessRecord(int mode,int level,float fraction){this(mode,level,fraction,-1);}
    public BrightnessRecord(int mode,int level,float fraction,int appliedLevel){this.mode=mode;this.level=level;this.fraction=fraction;this.appliedLevel=appliedLevel;}
}
