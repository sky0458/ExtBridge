package com.extbridge.helper.sky0458.domain;

import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.repo.LegacyOverlayRepository;
import java.util.List;
public final class LegacyOverlayDomain<S extends LegacyStatusRecord,T extends LegacyTaskRecord,Y extends LegacySystemRecord,M extends LegacyTelemetryRecord> {
    private static final String HELPER_PACKAGE="com.extbridge.helper.sky0458";
    private final LegacyOverlayRepository<S,T,Y,M> repo;
    public LegacyOverlayDomain(LegacyOverlayRepository<S,T,Y,M> repo){this.repo=repo;}
    public void apply(S st,List<T> tasks,Y sys,M telemetry){
        if(repo.destroyed())return;
        repo.cache(st,sys,telemetry);
        repo.notifyStatus(st);
        boolean a11y=repo.accessibilityRunning();
        if(st.connected&&st.mirrorMode==1){
            if(repo.blackoutActive())repo.disableBlackout();
            repo.detachDesktop();
            if((a11y||repo.canDrawOverlays())&&st.sideVdId>0&&st.mirrorSideMode>0&&st.mirW>0){
                MirrorSideConfig requested=repo.requestedMirror(st,a11y);
                if(!requested.same(repo.attachedMirror()))repo.attachMirror(st,requested);
                repo.refreshMirror(st);
                repo.syncMirrorEdge(st);
            }else{
                repo.detachMirrorEdge();repo.detachMirror();
            }
            return;
        }
        repo.detachMirrorEdge();repo.detachMirror();
        if(!st.connected||st.vdId<=0){
            if(repo.blackoutActive())repo.disableBlackout();
            repo.detachDesktop();
            return;
        }
        if(!a11y&&!repo.canDrawOverlays())return;
        int targetDpi=computeOverlayDpi(st);
        if(st.vdId!=repo.attachedDesktopId()||a11y!=repo.observedAccessibility()||targetDpi!=repo.overlayDpi()){
            repo.attachDesktop(st);
        }else if(st.virtW!=repo.overlayWidth()||st.virtH!=repo.overlayHeight()){
            repo.resizeDesktop(st);
        }
        repo.setLauncherHome(repo.inLauncherHost()||launcherTop(tasks));
        repo.refreshDesktopControls(st,tasks);
    }
    public static int computeOverlayDpi(LegacyStatusRecord st){
        int reqDpi=(st!=null&&st.virtDpi>0)?st.virtDpi:240;
        int virtW=(st!=null&&st.virtW>0)?st.virtW:2560;
        int virtH=(st!=null&&st.virtH>0)?st.virtH:1440;
        int maxDpiForEdge=Math.max(80,Math.round(Math.min(virtW,virtH)*160f/720f));
        return Math.max(80,Math.min(reqDpi,maxDpiForEdge));
    }
    public static boolean launcherTop(List<? extends LegacyTaskRecord> tasks){
        if(tasks==null)return false;
        for(LegacyTaskRecord t:tasks)if(t.isTopExt())return HELPER_PACKAGE.equals(t.pkg);
        return true;
    }
}
