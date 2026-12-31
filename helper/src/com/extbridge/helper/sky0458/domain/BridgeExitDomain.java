package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.BridgeRuntimeHooks;
import com.extbridge.helper.sky0458.repo.BridgeExitRepository;
/** Explicit user exit: old stop gate, capture release, overlays, tasks, daemon and process sequence. */
public final class BridgeExitDomain<C>{
    private final BridgeExitRepository<C> repo;
    public BridgeExitDomain(BridgeExitRepository<C> repo){this.repo=repo;}
    public void exit(C context){
        repo.markStopping();
        repo.finishCapture();
        C appCtx=context!=null?repo.applicationContext(context):repo.runningContext();
        repo.stopPrivateAdb(appCtx);
        BridgeRuntimeHooks svc=repo.runningHooks();
        if(svc==null||!svc.prepareExit()){
            if(appCtx!=null)repo.cancelNotification(appCtx);
        }
        if(appCtx!=null)repo.finishTasks(appCtx);
        repo.worker(()->{
            try{
                for(int i=0;i<8&&!repo.binderReady();i++)repo.sleep(200);
                repo.shutdownDaemon(appCtx);
            }catch(Throwable ignored){}
            try{repo.sleep(160);}catch(Throwable ignored){}
            if(svc!=null)try{svc.stopSelf();}catch(Throwable ignored){}
            try{repo.sleep(80);}catch(Throwable ignored){}
            repo.terminateProcess();
        });
    }
}
