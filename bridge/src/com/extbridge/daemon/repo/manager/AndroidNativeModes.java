package com.extbridge.daemon.repo.manager;

import android.view.Display;
import com.extbridge.daemon.model.NativeModeFacts;
import java.util.ArrayList;
import java.util.List;
/** Preserve array indices for exact Display.Mode identity. */
public final class AndroidNativeModes {
    private AndroidNativeModes(){}
    public static List<NativeModeFacts> describe(Display.Mode[] modes){
        List<NativeModeFacts> facts=new ArrayList<>();
        if(modes!=null)for(Display.Mode m:modes)facts.add(m==null?null:new NativeModeFacts(m.getPhysicalWidth(),m.getPhysicalHeight(),m.getRefreshRate()));
        return facts;
    }
}
