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
    public void noteCapturedPointer(){domain.noteCapturedPointer();}
    public void edgeCapture(boolean enter){domain.edgeCapture(enter);}
}
