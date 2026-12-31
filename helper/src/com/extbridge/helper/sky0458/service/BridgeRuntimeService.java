package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.model.BridgeRuntimeHooks;
import com.extbridge.helper.sky0458.domain.BridgeRuntimeDomain;
public final class BridgeRuntimeService<C>{
    private final BridgeRuntimeDomain<C> domain;
    public BridgeRuntimeService(BridgeRuntimeDomain<C> domain){this.domain=domain;}
    public boolean stopping(){return domain.stopping();}
    public void setStopping(boolean v){domain.setStopping(v);}
    public void publish(BridgeRuntimeHooks hooks){domain.publish(hooks);}
    public void publish(C context,BridgeRuntimeHooks hooks){domain.publish(context,hooks);}
    public C runningContext(){return domain.runningContext();}
    public BridgeRuntimeHooks runningHooks(){return domain.runningHooks();}
    public void ensureStarted(C ctx){domain.ensureStarted(ctx);}
    public void refresh(C ctx){domain.refresh(ctx);}
    public com.extbridge.helper.sky0458.model.CapturedMotionSettings captureSettings(){return domain.captureSettings();}
    public void moveCursor(float x,float y,boolean pressing){domain.moveCursor(x,y,pressing);}
    public int rightClickTarget(int x,int y){return domain.rightClickTarget(x,y);}
    public boolean blackoutActive(){return domain.blackoutActive();}
    public void toggleBlackout(C ctx){domain.toggleBlackout(ctx);}
    public void dockHidden(boolean v){domain.dockHidden(v);}
    public void overlayHostChanged(){domain.overlayHostChanged();}
    public void hostTouch(float x,float y){domain.hostTouch(x,y);}
    public void assignSplit(int slot,int tid,String pkg,String cls){domain.assignSplit(slot,tid,pkg,cls);}
    public void refreshPreferences(){domain.refreshPreferences();}
    public boolean deleteHostedWidget(int id){return domain.deleteHostedWidget(id);}
    public void noteCapturedPointer(){domain.noteCapturedPointer();}
    public void edgeCapture(boolean enter){domain.edgeCapture(enter);}
}
