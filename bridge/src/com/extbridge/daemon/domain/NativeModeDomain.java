package com.extbridge.daemon.domain;

import com.extbridge.daemon.model.NativeModeFacts;
import com.extbridge.common.domain.DisplaySettings;
import java.util.List;

/** Preference among reported modes, not evidence of physical transport or successful switching. */
public final class NativeModeDomain {
    private NativeModeDomain(){}
    public static int chooseIndex(List<NativeModeFacts> modes){
        if(modes==null||modes.isEmpty())return -1;
        boolean has50Plus=false;
        for(NativeModeFacts m:modes){
            if(m!=null&&m.fps>=49.5f&&DisplaySettings.validDims(m.width,m.height)){
                has50Plus=true;break;
            }
        }
        int best=-1;
        long bestArea=-1L;
        float bestFpsScore=-1f;
        for(int i=0;i<modes.size();i++){
            NativeModeFacts m=modes.get(i);
            if(m==null||!DisplaySettings.validDims(m.width,m.height))continue;
            if(has50Plus&&m.fps<49.5f)continue;
            long area=(long)m.width*(long)m.height;
            float fpsScore=Math.min(m.fps,120f);
            if(area>bestArea||(area==bestArea&&fpsScore>bestFpsScore+0.2f)){
                best=i;bestArea=area;bestFpsScore=fpsScore;
            }
        }
        return best;
    }
}
