package com.extbridge.helper.sky0458.repo;
import com.extbridge.helper.sky0458.model.BridgeRuntimeHooks;
public interface BridgeExitRepository<C>{
    void markStopping();
    void finishCapture();
    C applicationContext(C input);
    C runningContext();
    BridgeRuntimeHooks runningHooks();
    void stopPrivateAdb(C context);
    void cancelNotification(C context);
    void finishTasks(C context);
    boolean binderReady();
    void shutdownDaemon(C context);
    void sleep(long millis) throws InterruptedException;
    void worker(Runnable task);
    void terminateProcess();
}
