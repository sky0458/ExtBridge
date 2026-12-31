package com.extbridge.daemon.domain;

import com.extbridge.daemon.model.LegacyOutputStatus;
import com.extbridge.daemon.repo.LegacyOutputCommands;
public final class LegacyOutputCommandDomain {
    private final LegacyOutputCommands repo;
    public LegacyOutputCommandDomain(LegacyOutputCommands repo){this.repo=repo;}
    public LegacyOutputStatus status(){return repo.status();}
    public boolean applyConfig(int w,int h,int dpi,int fpsX100,int phys,int rotation){return repo.applyConfig(w,h,dpi,fpsX100,phys,rotation);}
    public int lastPhysicalResult(){return repo.lastPhysicalResult();}
    public int physicalWidth(){return repo.physicalWidth();}
    public int physicalHeight(){return repo.physicalHeight();}
    public int physicalFpsX100(){return repo.physicalFpsX100();}
    public void rebuild(){repo.rebuild();}
    public void setMirrorMode(int request){repo.setMirrorMode(request);}
    public int mirrorMode(){return repo.mirrorMode();}
    public void setFullscreenPolicy(int request){repo.setFullscreenPolicy(request);}
    public int fullscreenPolicy(){return repo.fullscreenPolicy();}
    public int setRotation(int request){return repo.setRotation(request);}
    public void setSideMode(int request){repo.setSideMode(request);}
    public int sideMode(){return repo.sideMode();}
    public void beginShutdown(){repo.beginShutdown();}
    public void scheduleExit(){repo.scheduleExit();}
}
