package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.MirrorSideTheme;
import com.extbridge.helper.sky0458.model.MirrorWingSource;
import com.extbridge.helper.sky0458.model.MirrorWingState;
import com.extbridge.helper.sky0458.repo.MirrorSideRepository;
/** Side-controller rendering/interaction geometry, using a single published live overlay source. */
public final class MirrorSideDomain<C,CTX>{
    private final MirrorSideRepository<CTX> repo;
    private volatile MirrorWingSource<C> source;
    public MirrorSideDomain(MirrorSideRepository<CTX> repo){this.repo=repo;}
    public void publish(MirrorWingSource<C> s){source=s;}
    private static boolean useRight(MirrorWingState s,int slot){return slot==1&&s.right.present&&s.right.w>0;}
    public int[] meta(int slot){
        MirrorWingSource<C> current=source;
        if(current==null)return null;
        MirrorWingState s=current.state();
        if(s==null||s.vdId<=0)return null;
        boolean dual=s.left.present&&s.right.present&&s.left.w>0&&s.right.w>0;
        MirrorWingState.Wing w=useRight(s,slot)?s.right:s.left;
        if(w.w<=0||w.h<=0)return null;
        return new int[]{w.x,w.y,w.w,w.h,s.physW,s.physH,s.vdId,dual?1:0,s.sideMode};
    }
    public boolean render(C canvas,int dw,int dh,int slot){
        MirrorWingSource<C> current=source;
        if(current==null||canvas==null||dw<=0||dh<=0)return false;
        MirrorWingState s=current.state();
        if(s==null)return false;
        boolean right=useRight(s,slot);MirrorWingState.Wing w=right?s.right:s.left;
        return w.present&&w.w>0&&w.h>0&&current.draw(canvas,right,w.w,w.h,dw,dh);
    }
    public MirrorSideTheme theme(CTX ctx){return repo.theme(ctx);}
    public void align(CTX ctx){repo.setSideMode(repo.sideMode()==1?2:1);repo.refresh(ctx);}
    public void dex(CTX ctx){repo.setMirrorMode(0);repo.refresh(ctx);}
    public void touch(int action,float x,float y){repo.touch(action,x,y);}
    public static int[] fit(int availW,int availH,int ww,int wh,int dp80,int dp340,int dp300,boolean boost){
        float fitScale=Math.min(availW/(float)ww,availH/(float)wh);
        int dstW=Math.max(dp80,Math.round(ww*fitScale));
        int dstH=Math.max(dp80,Math.round(wh*fitScale));
        if(boost){
            if(ww<wh)dstW=Math.min(availW,Math.max(dstW,Math.min(dp340,Math.round(dstW*1.55f))));
            else if(ww>wh)dstH=Math.min(availH,Math.max(dstH,Math.min(dp300,Math.round(dstH*1.35f))));
        }
        return new int[]{dstW,dstH};
    }
    public static float[] mapTouch(int[] meta,float x,float y,int width,int height){
        if(meta==null||width<=0||height<=0)return null;
        float rx=Math.max(0f,Math.min(1f,x/(float)width));
        float ry=Math.max(0f,Math.min(1f,y/(float)height));
        return new float[]{meta[0]+rx*meta[2],meta[1]+ry*meta[3]};
    }
}
