package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.BridgeRuntimeHooks;
import com.extbridge.helper.sky0458.model.CapturedMotionSettings;
import com.extbridge.helper.sky0458.model.MirrorOptions;
import com.extbridge.helper.sky0458.repo.BridgeRuntimeRepository;
public final class BridgeRuntimeDomain<C>{
    private final BridgeRuntimeRepository<C> repo;
    private volatile boolean stopping;
    private volatile BridgeRuntimeHooks running;
    public BridgeRuntimeDomain(BridgeRuntimeRepository<C> repo){this.repo=repo;}
    public boolean stopping(){return stopping;}
    public void setStopping(boolean value){stopping=value;}
    public void publish(BridgeRuntimeHooks value){running=value;}
    public void ensureStarted(C context){
        if(stopping||context==null)return;
        BridgeRuntimeHooks current=running;
        if(current!=null&&!current.destroyed()){refresh(context);return;}
        repo.start(context);
    }
    public void refresh(C context){
        if(stopping)return;
        BridgeRuntimeHooks current=running;
        if(current!=null)current.refresh();
    }
    public CapturedMotionSettings captureSettings(){
        BridgeRuntimeHooks current=running;
        return current==null?new CapturedMotionSettings(MirrorOptions.SPEED_MULTS[2],0,0):current.captureSettings();
    }
    public void noteCapturedPointer(){BridgeRuntimeHooks current=running;if(current!=null)current.noteCapturedPointer();}
    public void edgeCapture(boolean entered){
        BridgeRuntimeHooks current=running;
        if(current!=null)current.edgeCapture(entered);
    }
}
