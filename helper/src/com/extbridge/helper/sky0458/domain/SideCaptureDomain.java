package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.repo.SideCaptureRepository;
/** Fallback Activity admission/active ownership, not an input permission. */
public final class SideCaptureDomain<C>{
    private final SideCaptureRepository<C> repo;
    private static final class Active{final Object token;final Runnable finish;Active(Object t,Runnable f){token=t;finish=f;}}
    private volatile Active active;
    public SideCaptureDomain(SideCaptureRepository<C> repo){this.repo=repo;}
    public synchronized void publish(Object identity,Runnable finish){active=new Active(identity,finish);}
    public synchronized void clear(Object identity){if(active!=null&&active.token==identity)active=null;}
    public void finishActive(){Active current=active;if(current!=null)current.finish.run();}
    public void launch(C context){if(context!=null)repo.launch(context);}
    public void release(){repo.releaseDaemonCapture();}
    public boolean watchdogExit(boolean closing,boolean finishing,boolean captured){return !closing&&!finishing&&!captured;}
    public boolean touchExit(boolean touchscreen,boolean hasPointer,boolean mouseTool){return touchscreen||(hasPointer&&!mouseTool);}
}
