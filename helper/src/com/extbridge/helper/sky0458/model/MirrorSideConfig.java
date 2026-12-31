package com.extbridge.helper.sky0458.model;

import java.util.Objects;
/** Mirror sidebar identity: geometry and local settings, not refresh rate. */
public final class MirrorSideConfig {
    public final int vdId,physW,physH,x,y,w,h,mode,leftWidget,rightWidget;
    public final boolean a11y;
    public final String presets,memo,theme,ratio;
    public MirrorSideConfig(int vdId,int physW,int physH,int x,int y,int w,int h,int mode,boolean a11y,
                            int leftWidget,int rightWidget,String presets,String memo,String theme,String ratio){
        this.vdId=vdId;this.physW=physW;this.physH=physH;this.x=x;this.y=y;this.w=w;this.h=h;this.mode=mode;
        this.a11y=a11y;this.leftWidget=leftWidget;this.rightWidget=rightWidget;
        this.presets=presets;this.memo=memo;this.theme=theme;this.ratio=ratio;
    }
    public boolean same(MirrorSideConfig other){
        return other!=null&&vdId==other.vdId&&physW==other.physW&&physH==other.physH
                &&x==other.x&&y==other.y&&w==other.w&&h==other.h&&mode==other.mode&&a11y==other.a11y
                &&leftWidget==other.leftWidget&&rightWidget==other.rightWidget&&Objects.equals(presets,other.presets)
                &&Objects.equals(memo,other.memo)&&Objects.equals(theme,other.theme)&&Objects.equals(ratio,other.ratio);
    }
}
