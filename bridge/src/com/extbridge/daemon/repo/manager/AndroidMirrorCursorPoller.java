package com.extbridge.daemon.repo.manager;
import android.graphics.PointF;
import android.os.*;
import java.lang.reflect.Method;
import java.util.function.*;
import com.extbridge.daemon.model.MirrorPollFacts;
import com.extbridge.daemon.repo.MirrorCursorPollCallbacks;
/** Owns the single live cursor-poll runnable and platform cursor query. */
public final class AndroidMirrorCursorPoller{
    private final Supplier<Handler> handler;
    private final Supplier<Method> cursorMethod;
    private final Supplier<Object> inputManager;
    private final MirrorCursorPollCallbacks callbacks;
    private final LongToIntFunction pollDelay;
    private volatile Runnable task;
    private volatile long lastSizeCheck;
    public AndroidMirrorCursorPoller(Supplier<Handler> handler,Supplier<Method> method,Supplier<Object> manager,MirrorCursorPollCallbacks callbacks,LongToIntFunction pollDelay){
        this.handler=handler;this.cursorMethod=method;this.inputManager=manager;this.callbacks=callbacks;this.pollDelay=pollDelay;
    }
    public void start(){
        Handler h=handler.get();if(h==null||cursorMethod.get()==null||inputManager.get()==null)return;
        callbacks.resetSample();
        task=new Runnable(){
            private long lastActiveMove=SystemClock.uptimeMillis();
            public void run(){
                if(callbacks.shuttingDown()||!callbacks.mirrorMode()||!callbacks.hasCursorSurface()||task!=this)return;
                int delay=250;long now=SystemClock.uptimeMillis();
                if(now-lastSizeCheck>=240L){lastSizeCheck=now;callbacks.checkDisplay0Size();}
                MirrorPollFacts g=callbacks.geometry();
                if(!callbacks.captured()&&callbacks.physicalCursorPresent()&&g.valid()){
                    delay=pollDelay.applyAsInt(now-lastActiveMove);
                    try{
                        Object res=cursorMethod.get().invoke(inputManager.get(),0);
                        if(res instanceof PointF){
                            PointF pt=(PointF)res;
                            if(callbacks.sample(pt.x,pt.y,now,g)){lastActiveMove=now;delay=16;}
                        }
                    }catch(Throwable ignored){}
                }
                Handler h=handler.get();
                if(h!=null&&!callbacks.shuttingDown()&&callbacks.mirrorMode()&&task==this)h.postDelayed(this,delay);
            }
        };
        h.postDelayed(task,80L);
    }
    public void stop(){
        Runnable r=task;task=null;Handler h=handler.get();
        if(r!=null&&h!=null)try{h.removeCallbacks(r);}catch(Throwable ignored){}
    }
}
