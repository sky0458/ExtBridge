package com.extbridge.daemon.service;
import com.extbridge.daemon.domain.PointerMotionDomain;
import com.extbridge.daemon.model.PointerGeometry;
public final class PointerMotionService {
    private final PointerMotionDomain domain;
    public PointerMotionService(PointerMotionDomain domain){this.domain=domain;}
    public float x(){return domain.x();}public float y(){return domain.y();}
    public float[] position(){return domain.position();}
    public boolean captured(){return domain.captured();}public int dragDisplay(){return domain.dragDisplay();}
    public boolean gestureActive(){return domain.gestureActive();}
    public void center(float x,float y){domain.center(x,y);}
    public void centerMirror(float x,float y){domain.centerMirror(x,y);}
    public void limit(float x,float y){domain.limit(x,y);}
    public void resetPoll(){domain.resetPoll();}
    public void clearGesture(){domain.clearGesture();}
    public boolean stopCapture(){return domain.stopCapture();}
    public boolean pollSample(float x,float y,long now,PointerGeometry g){return domain.pollSample(x,y,now,g);}
    public void releaseStale(){domain.releaseStaleMouseDragOnHelperDeath();}
    public void mouse(int type,float a,float b){domain.injectMouseActionLocked(type,a,b);}
    public void sideTouch(int action,float x,float y){domain.handleSideDirectTouchLocked(action,x,y);}
    public boolean capturedMouse(int type,float a,float b,float c){return domain.handleCapturedMirrorMouseLocked(type,a,b,c);}
    public boolean hover(float x,float y){return domain.triggerEdgeHoverEntry(x,y);}
}
