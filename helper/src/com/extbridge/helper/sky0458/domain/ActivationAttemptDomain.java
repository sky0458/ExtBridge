package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.ActivationState;
import com.extbridge.helper.sky0458.model.ActivationState.*;

/** One activation attempt at a time; no stale result after cancel or replacement. */
public final class ActivationAttemptDomain {
    private long serial;
    private boolean workerBusy;
    private ActivationState current=new ActivationState(0,null,Phase.IDLE);
    public synchronized long begin(Route route){
        if(workerBusy)return 0;
        workerBusy=true;
        current=new ActivationState(++serial,route,Phase.STARTING);return serial;
    }
    public synchronized boolean active(long epoch){return workerBusy&&epoch==current.epoch&&!current.terminal();}
    public synchronized boolean phase(long epoch,Phase phase){
        if(!active(epoch)||phase==Phase.CANCELLED)return false;
        current=new ActivationState(epoch,current.route,phase);return true;
    }
    public synchronized void finishWorker(long epoch){
        if(epoch!=current.epoch)return;
        if(!current.terminal())current=new ActivationState(epoch,current.route,Phase.FAILED);
        workerBusy=false;
    }
    public synchronized void cancel(){
        if(current.epoch>0){current=new ActivationState(current.epoch,current.route,Phase.CANCELLED);}
    }
    public synchronized boolean canNotify(long epoch){
        return current.epoch==epoch&&current.phase!=Phase.CANCELLED;
    }
    public synchronized ActivationState snapshot(){return current;}
}
