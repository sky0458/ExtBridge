package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.MonitorRecommendation;
import java.util.*;
/** Original monitor recommendation: prefer >=49.5Hz, area first, capped rate tie-break. */
public final class MonitorRecommendationDomain{
    private static final class Mode{int id,w,h;float fps;Mode(int id,int w,int h,float fps){this.id=id;this.w=w;this.h=h;this.fps=fps;}}
    public MonitorRecommendation recommend(String raw,int lastW,int lastH,float lastFps){
        List<Mode> modes=new ArrayList<>();
        if(raw!=null)for(String entry:raw.split(";",-1)){
            String[] kv=entry.split(":",-1);if(kv.length!=2)continue;
            String[] rf=kv[1].split("@",-1);if(rf.length!=2)continue;
            String[] wh=rf[0].split("x",-1);if(wh.length!=2)continue;
            try{
                int id=Integer.parseInt(kv[0]),w=Integer.parseInt(wh[0]),h=Integer.parseInt(wh[1]);float fps;
                try{fps=Float.parseFloat(rf[1]);}catch(NumberFormatException ignored){fps=60f;}
                if(Math.max(w,h)<640||Math.min(w,h)<480)continue;modes.add(new Mode(id,w,h,fps));
            }catch(NumberFormatException ignored){}
        }
        boolean has50=false;for(Mode m:modes)if(m.fps>=49.5f)has50=true;
        long maxArea=-1L;float bestScore=-1f,bestFps=60f;int id=-1,w=0,h=0;
        for(Mode m:modes){
            if(has50&&m.fps<49.5f)continue;
            long area=(long)m.w*m.h;float score=Math.min(m.fps,120f);
            if(area>maxArea||(area==maxArea&&score>bestScore+.2f)){
                maxArea=area;bestScore=score;id=m.id;w=m.w;h=m.h;bestFps=m.fps;
            }
        }
        if(w<=0||h<=0){if(lastW>=640&&lastH>=480){w=lastW;h=lastH;bestFps=lastFps;}else{w=2560;h=1440;bestFps=60f;}}
        int edge=Math.min(w,h),dpi=edge>=2000?320:edge>=1360?240:edge>=1000?200:160;
        return new MonitorRecommendation(id,w,h,dpi,bestFps);
    }
}
