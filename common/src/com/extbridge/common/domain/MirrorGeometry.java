package com.extbridge.common.domain;

/** Original mirror fit/side policy; rendering and pointer read the same immutable geometry. */
public final class MirrorGeometry {
    public final int d0W,d0H,mirX,mirY,mirW,mirH;
    public MirrorGeometry(int d0W,int d0H,int mirX,int mirY,int mirW,int mirH) {
        this.d0W=d0W;this.d0H=d0H;this.mirX=mirX;this.mirY=mirY;this.mirW=mirW;this.mirH=mirH;
    }
    public static MirrorGeometry fit(int w,int h,int d0W,int d0H,int sideMode,int edgeMin) {
        float fit=Math.min(w/(float)d0W,h/(float)d0H);
        int mw=Math.max(1,Math.round(d0W*fit)), mh=Math.max(1,Math.round(d0H*fit));
        int x=Math.max(0,(w-mw)/2),y=Math.max(0,(h-mh)/2);
        if(w-mw>=edgeMin) {
            if(sideMode==1)x=0;
            else if(sideMode==2)x=Math.max(0,w-mw);
        } else if(h-mh>=edgeMin) {
            if(sideMode==1)y=0;
            else if(sideMode==2)y=Math.max(0,h-mh);
        }
        return new MirrorGeometry(d0W,d0H,x,y,mw,mh);
    }
    public boolean inside(float x,float y) {
        return mirW>0&&mirH>0&&x>=mirX&&x<mirX+mirW&&y>=mirY&&y<mirY+mirH;
    }
    public float mapX(int target,float x,int physicalW) {
        if(target==0&&mirW>0&&d0W>0) return Math.max(0f,Math.min(d0W-1f,(x-mirX)*d0W/(float)mirW));
        return Math.max(0f,Math.min(physicalW-1f,x));
    }
    public float mapY(int target,float y,int physicalH) {
        if(target==0&&mirH>0&&d0H>0) return Math.max(0f,Math.min(d0H-1f,(y-mirY)*d0H/(float)mirH));
        return Math.max(0f,Math.min(physicalH-1f,y));
    }
}
