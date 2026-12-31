package com.extbridge.daemon.service;

import com.extbridge.daemon.model.LegacyOutputStatus;
import com.extbridge.daemon.domain.LegacyOutputCommandDomain;
public final class LegacyOutputCommandService {
    private final LegacyOutputCommandDomain domain;
    public LegacyOutputCommandService(LegacyOutputCommandDomain domain){this.domain=domain;}
    public LegacyOutputStatus status(){return domain.status();}
    public boolean applyConfig(int w,int h,int dpi,int fpsX100,int phys,int rotation){return domain.applyConfig(w,h,dpi,fpsX100,phys,rotation);}
    public int lastPhysicalResult(){return domain.lastPhysicalResult();}
    public int physicalWidth(){return domain.physicalWidth();}
    public int physicalHeight(){return domain.physicalHeight();}
    public int physicalFpsX100(){return domain.physicalFpsX100();}
    public void rebuild(){domain.rebuild();}
    public void setMirrorMode(int request){domain.setMirrorMode(request);}
    public int mirrorMode(){return domain.mirrorMode();}
    public void setFullscreenPolicy(int request){domain.setFullscreenPolicy(request);}
    public int fullscreenPolicy(){return domain.fullscreenPolicy();}
    public int setRotation(int request){return domain.setRotation(request);}
    public void setSideMode(int request){domain.setSideMode(request);}
    public int sideMode(){return domain.sideMode();}
    public void beginShutdown(){domain.beginShutdown();}
    public void scheduleExit(){domain.scheduleExit();}
}
