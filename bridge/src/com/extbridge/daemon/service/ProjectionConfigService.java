package com.extbridge.daemon.service;
import com.extbridge.daemon.model.*;
import com.extbridge.daemon.domain.ProjectionConfigDomain;
public final class ProjectionConfigService{
    private final ProjectionConfigDomain d;
    public ProjectionConfigService(ProjectionConfigDomain d){this.d=d;}
    public int physicalWidth(){return d.physicalWidth();}public int physicalHeight(){return d.physicalHeight();}public float physicalFps(){return d.physicalFps();}
    public int virtualWidth(){return d.virtualWidth();}public int virtualHeight(){return d.virtualHeight();}public int dpi(){return d.dpi();}
    public float virtualFps(){return d.virtualFps();}public int rotation(){return d.rotation();}
    public boolean explicit(){return d.explicit();}public int lastPhysicalResult(){return d.lastPhysicalResult();}
    public String modesSummary(){return d.modesSummary();}
    public boolean load(){return d.load();}public void save(){d.save();}
    public PhysicalModeDelta observeCurrent(){return d.observeCurrent();}
    public void prepareDesktop(){d.prepareDesktop();}
    public void syncPhysical(){d.syncPhysical();}
    public boolean apply(int w,int h,int dpi,int fps,int mode,int rot){return d.apply(w,h,dpi,fps,mode,rot);}
    public int rotate(int request){return d.rotate(request);}
}
