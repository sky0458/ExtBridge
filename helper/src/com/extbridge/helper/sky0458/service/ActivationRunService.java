package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.ActivationAttemptDomain;
import com.extbridge.helper.sky0458.model.ActivationState;
import com.extbridge.helper.sky0458.model.ActivationState.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

/** Serial ownership/typed phases, cancellable local worker and generation-fenced result delivery.
 * The port must check cancellation before any privileged command; a remote command already
 * accepted cannot be retroactively cancelled by Thread.interrupt and needs its own stop acknowledgement.
 */
public final class ActivationRunService {
    private final ActivationAttemptDomain domain;
    private final ExecutorService executor;
    private volatile Thread worker;
    public ActivationRunService(ActivationAttemptDomain domain,ExecutorService executor){this.domain=domain;this.executor=executor;}
    public final class Attempt {
        public final long epoch;
        private Attempt(long epoch){this.epoch=epoch;}
        public boolean active(){return domain.active(epoch)&&!Thread.currentThread().isInterrupted();}
        public void requireActive(){if(!active())throw new CancellationException("activation cancelled");}
        public void phase(Phase phase){domain.phase(epoch,phase);}
        public boolean canNotify(){return domain.canNotify(epoch);}
    }
    public synchronized boolean submit(Route route,Consumer<Attempt> action){
        long epoch=domain.begin(route);if(epoch==0)return false;
        try{
            executor.execute(()->{
                synchronized(ActivationRunService.this){worker=Thread.currentThread();}
                try{
                    Attempt attempt=new Attempt(epoch);
                    if(attempt.active())action.accept(attempt);
                }finally{
                    synchronized(ActivationRunService.this){worker=null;domain.finishWorker(epoch);Thread.interrupted();}
                }
            });
        }catch(RejectedExecutionException closed){domain.finishWorker(epoch);return false;}
        return true;
    }
    public synchronized void cancel(){domain.cancel();Thread t=worker;if(t!=null)t.interrupt();}
    public synchronized void cancelAndAfterIdle(Runnable cleanup){cancel();executor.execute(cleanup);}
    public synchronized void afterIdle(Runnable cleanup){executor.execute(cleanup);}
    public ActivationState state(){return domain.snapshot();}
}
