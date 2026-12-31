package com.extbridge.daemon.service;
import com.extbridge.common.model.Screen;
import com.extbridge.common.domain.MirrorGeometry;
import com.extbridge.daemon.domain.ProjectionRuntimeDomain;
public final class ProjectionRuntimeService{
    private final ProjectionRuntimeDomain d;public ProjectionRuntimeService(ProjectionRuntimeDomain d){this.d=d;}
    public Screen target(){return d.target();}public boolean suspended(){return d.suspended();}public boolean accepted(){return d.accepted();}public long generation(){return d.generation();}
    public int extId(){return d.extId();}public int desktopId(){return d.desktopId();}public int sideId(){return d.sideId();}public int lastPushedId(){return d.lastPushedId();}
    public void markPushed(int id){d.markPushed(id);}public String unique(){return d.unique();}public String render(){return d.render();}
    public int mirrorMode(){return d.mirrorMode();}public int sideMode(){return d.sideMode();}public int fullscreenPolicy(){return d.fullscreenPolicy();}
    public boolean forceRebuild(){return d.forceRebuild();}public boolean sideAttempted(){return d.sideAttempted();}public int lastSideAttempt(){return d.lastSideAttempt();}
    public MirrorGeometry geometry(){return d.geometry();}public int d0W(){return d.d0W();}public int d0H(){return d.d0H();}
    public void clearForce(){d.clearForce();}public void clearSideAttempt(){d.clearSideAttempt();}public void loadPolicy(int full,int side){d.loadPolicy(full,side);}
    public void resetMirror(){d.resetMirror();}public void requestLegacy(){d.requestLegacy();}public void suspendLegacy(){d.suspendLegacy();}
    public boolean inputAuthorized(long gen){return d.inputAuthorized(gen);}
    public boolean canRunLease(long gen){return d.canRunLease(gen);}
    public void removed(int id){d.removed(id);}public void invalidate(){d.invalidate();}public void clearCreated(){d.clearCreated();}public void clearProjectionState(){d.clearProjectionState();}
    public void failAttach(String c){d.failAttach(c);}public void beforeTick(){d.beforeTick();}public void tickLocked(){d.tickLocked();}
    public void attachDesktop(int id){d.attachDesktop(id);}public void attachMirror(int id){d.attachMirror(id);}
    public boolean updateMirrorGeometry(boolean notify){return d.updateMirrorGeometry(notify);}public boolean applyTransform(){return d.applyTransform();}public boolean reassert(){return d.reassert();}
    public void unbind(boolean requested,int id){d.unbind(requested,id);}public boolean oldGestureValid(int drag){return d.oldGestureValid(drag);}
    public void liveResize(){d.liveResize();}public void rebuild(){d.rebuild();}
    public void setMirror(int r){d.setMirror(r);}public void setFullscreen(int r){d.setFullscreen(r);}public void setSide(int r){d.setSide(r);}
    public void requestMirrorRebuild(){d.requestMirrorRebuild();}
}
