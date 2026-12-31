package com.extbridge.daemon.model;
/** One immutable observation of the live mirror fit; no actual panel claims. */
public final class MirrorPollFacts{
    public final int d0W,d0H,mirX,mirY,mirW,mirH;
    public MirrorPollFacts(int w,int h,int x,int y,int mw,int mh){d0W=w;d0H=h;mirX=x;mirY=y;mirW=mw;mirH=mh;}
    public boolean valid(){return mirW>0&&mirH>0&&d0W>0&&d0H>0;}
}
