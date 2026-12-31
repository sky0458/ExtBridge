package com.extbridge.helper.sky0458.model;
/** Current overlay facts; no UI object, platform authority or guessed output. */
public final class MirrorWingState{
    public static final class Wing{
        public final boolean present;public final int x,y,w,h;
        public Wing(boolean present,int x,int y,int w,int h){this.present=present;this.x=x;this.y=y;this.w=w;this.h=h;}
    }
    public final Wing left,right;public final int physW,physH,vdId,sideMode;
    public MirrorWingState(Wing l,Wing r,int pw,int ph,int id,int mode){left=l;right=r;physW=pw;physH=ph;vdId=id;sideMode=mode;}
}
