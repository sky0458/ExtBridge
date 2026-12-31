package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.BridgeRuntimeHooks;
import com.extbridge.helper.sky0458.model.CapturedMotionSettings;
import com.extbridge.helper.sky0458.model.MirrorOptions;
import com.extbridge.helper.sky0458.repo.BridgeRuntimeRepository;
public final class BridgeRuntimeDomain<C>{
    private final BridgeRuntimeRepository<C> repo;
    private volatile boolean stopping;
    private static final class Active<C>{final C context;final BridgeRuntimeHooks hooks;Active(C c,BridgeRuntimeHooks h){context=c;hooks=h;}}
    private volatile Active<C> active;
    public BridgeRuntimeDomain(BridgeRuntimeRepository<C> repo){this.repo=repo;}
    public boolean stopping(){return stopping;}
    public void setStopping(boolean value){stopping=value;}
    public void publish(BridgeRuntimeHooks value){publish(null,value);}
    public void publish(C context,BridgeRuntimeHooks hooks){active=hooks==null?null:new Active<>(context,hooks);}
    public C runningContext(){Active<C> a=active;return a==null?null:a.context;}
    public BridgeRuntimeHooks runningHooks(){Active<C> a=active;return a==null?null:a.hooks;}
    public void ensureStarted(C context){
        if(stopping||context==null)return;
        BridgeRuntimeHooks current=runningHooks();
        if(current!=null&&!current.destroyed()){refresh(context);return;}
        repo.start(context);
    }
    public void refresh(C context){
        if(stopping)return;
        BridgeRuntimeHooks current=runningHooks();
        if(current!=null)current.refresh();
    }
    public CapturedMotionSettings captureSettings(){
        BridgeRuntimeHooks current=runningHooks();
        return current==null?new CapturedMotionSettings(MirrorOptions.SPEED_MULTS[2],0,0):current.captureSettings();
    }
    public void noteCapturedPointer(){BridgeRuntimeHooks current=runningHooks();if(current!=null)current.noteCapturedPointer();}
    public void edgeCapture(boolean entered){
        BridgeRuntimeHooks current=runningHooks();
        if(current!=null)current.edgeCapture(entered);
    }
}
