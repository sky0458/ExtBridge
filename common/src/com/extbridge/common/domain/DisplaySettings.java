package com.extbridge.common.domain;

/** Values preserve v3.5.6 validation and mirroring startup defaults. */
public final class DisplaySettings {
    private DisplaySettings(){}
    public static boolean validDims(int w,int h) {
        return Math.max(w,h)>=640&&Math.max(w,h)<=7680&&Math.min(w,h)>=480&&Math.min(w,h)<=4320;
    }
    public static int normalizeRotation(int r){return ((r%4)+4)%4;}
    public static float clampFps(float fps,float fallback){return !Float.isFinite(fps)||fps<15f?fallback:Math.min(360f,fps);}
    public static int autoDpi(int w,int h){return Math.max(120,Math.min(280,Math.round(Math.min(w,h)*160f/1440f)));}
    public static float splitRatio(float ratio){return Math.max(0.25f,Math.min(0.75f,ratio));}
    public static int[] splitRect(int width,int height,int gap,int slot,float ratio) {
        int sw=Math.max(600,width),sh=Math.max(600,height);
        float r=splitRatio(ratio);int halfGap=gap/2;
        if(sh<=sw){
            int div=Math.max(Math.round(sw*.25f),Math.min(Math.round(sw*.75f),Math.round(sw*r)));
            return slot==0?new int[]{0,0,Math.max(240,div-halfGap),sh}:new int[]{Math.min(sw-240,div+halfGap),0,sw,sh};
        }
        int div=Math.max(Math.round(sh*.25f),Math.min(Math.round(sh*.75f),Math.round(sh*r)));
        return slot==0?new int[]{0,0,sw,Math.max(240,div-halfGap)}:new int[]{0,Math.min(sh-240,div+halfGap),sw,sh};
    }
}
