package com.extbridge.daemon.model;
/** Facts projected from the same immutable mirror geometry used by rendering. */
public final class PointerGeometry {
    public final int d0W,d0H,mirX,mirY,mirW,mirH;
    public PointerGeometry(int d0W,int d0H,int x,int y,int w,int h){this.d0W=d0W;this.d0H=d0H;mirX=x;mirY=y;mirW=w;mirH=h;}
}
