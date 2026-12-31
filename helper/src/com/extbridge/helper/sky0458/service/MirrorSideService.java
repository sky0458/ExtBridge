package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.MirrorSideDomain;
import com.extbridge.helper.sky0458.model.MirrorWingSource;
import com.extbridge.helper.sky0458.model.MirrorSideTheme;
public final class MirrorSideService<C,CTX>{
    private final MirrorSideDomain<C,CTX> domain;
    public MirrorSideService(MirrorSideDomain<C,CTX> d){domain=d;}
    public void publish(MirrorWingSource<C> s){domain.publish(s);}
    public int[] meta(int slot){return domain.meta(slot);}
    public boolean render(C c,int w,int h,int slot){return domain.render(c,w,h,slot);}
    public MirrorSideTheme theme(CTX context){return domain.theme(context);}
    public void align(CTX c){domain.align(c);}
    public void dex(CTX c){domain.dex(c);}
    public void touch(int action,float x,float y){domain.touch(action,x,y);}
    public int[] fit(int aw,int ah,int w,int h,int dp80,int dp340,int dp300,boolean boost){return MirrorSideDomain.fit(aw,ah,w,h,dp80,dp340,dp300,boost);}
    public float[] mapTouch(int[] meta,float x,float y,int w,int h){return MirrorSideDomain.mapTouch(meta,x,y,w,h);}
}
