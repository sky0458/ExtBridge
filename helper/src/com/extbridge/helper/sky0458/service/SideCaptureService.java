package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.SideCaptureDomain;
import java.util.concurrent.ExecutorService;
public final class SideCaptureService<C>{
    private final SideCaptureDomain<C> domain;
    public SideCaptureService(SideCaptureDomain<C> domain){this.domain=domain;}
    public void publish(Object token,Runnable finish){domain.publish(token,finish);}
    public void clear(Object token){domain.clear(token);}
    public void finishActive(){domain.finishActive();}
    public void launch(C c){domain.launch(c);}
    public boolean watchdogExit(boolean closing,boolean finishing,boolean captured){return domain.watchdogExit(closing,finishing,captured);}
    public boolean touchExit(boolean touchscreen,boolean hasPointer,boolean mouseTool){return domain.touchExit(touchscreen,hasPointer,mouseTool);}
    public void releaseAsync(ExecutorService exec){
        if(exec!=null&&!exec.isShutdown()){
            try{exec.execute(domain::release);return;}catch(Throwable ignored){}
        }
        releaseDetached();
    }
    public void releaseDetached(){new Thread(domain::release).start();}
}
