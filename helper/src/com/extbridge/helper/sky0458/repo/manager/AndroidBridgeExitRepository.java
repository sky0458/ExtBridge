package com.extbridge.helper.sky0458.repo.manager;
import android.content.Context;
import android.app.NotificationManager;
import android.app.ActivityManager;
import com.extbridge.helper.sky0458.repo.BridgeExitRepository;
import com.extbridge.helper.sky0458.model.BridgeRuntimeHooks;
import java.util.List;
import java.util.function.*;
/** Process/notification/task operations are only entered by explicit trusted user EXIT_ALL command. */
public final class AndroidBridgeExitRepository implements BridgeExitRepository<Context>{
    private final Runnable stop,finishCapture;
    private final Supplier<Context> runningContext;
    private final Supplier<BridgeRuntimeHooks> runningHooks;
    private final Consumer<Context> stopAdb,shutdown;
    private final BooleanSupplier binderReady;
    private final int notificationId;
    public AndroidBridgeExitRepository(Runnable stop,Runnable capture,Supplier<Context> context,Supplier<BridgeRuntimeHooks> hooks,
        Consumer<Context> adb,BooleanSupplier ready,Consumer<Context> shutdown,int notificationId){
        this.stop=stop;finishCapture=capture;runningContext=context;runningHooks=hooks;stopAdb=adb;binderReady=ready;this.shutdown=shutdown;this.notificationId=notificationId;
    }
    public void markStopping(){stop.run();}
    public void finishCapture(){finishCapture.run();}
    public Context applicationContext(Context input){return input.getApplicationContext();}
    public Context runningContext(){return runningContext.get();}
    public BridgeRuntimeHooks runningHooks(){return runningHooks.get();}
    public void stopPrivateAdb(Context ctx){stopAdb.accept(ctx);}
    public void cancelNotification(Context ctx){
        try{
            NotificationManager nm=(NotificationManager)ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if(nm!=null)nm.cancel(notificationId);
        }catch(Throwable ignored){}
    }
    public void finishTasks(Context ctx){
        try{
            ActivityManager am=(ActivityManager)ctx.getSystemService(Context.ACTIVITY_SERVICE);
            if(am!=null){
                List<ActivityManager.AppTask> tasks=am.getAppTasks();
                if(tasks!=null)for(ActivityManager.AppTask t:tasks)try{t.finishAndRemoveTask();}catch(Throwable ignored){}
            }
        }catch(Throwable ignored){}
    }
    public boolean binderReady(){return binderReady.getAsBoolean();}
    public void shutdownDaemon(Context ctx){shutdown.accept(ctx);}
    public void sleep(long ms)throws InterruptedException{Thread.sleep(ms);}
    public void worker(Runnable task){new Thread(task,"ExtBridgeExit").start();}
    public void terminateProcess(){android.os.Process.killProcess(android.os.Process.myPid());System.exit(0);}
}
