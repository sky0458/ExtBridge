package com.extbridge.daemon.repo.manager;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import java.util.function.*;
/** Owns display-0 geometry listener registration and the actual two callbacks. */
public final class AndroidMirrorGeometryListener{
    private final Supplier<DisplayManager> dm;private final Supplier<Handler> handler;
    private final BooleanSupplier active;private final Runnable sync;private final BiConsumer<Runnable,Long> postLease;
    private volatile DisplayManager.DisplayListener listener;
    public AndroidMirrorGeometryListener(Supplier<DisplayManager> dm,Supplier<Handler> handler,BooleanSupplier active,Runnable sync,BiConsumer<Runnable,Long> postLease){
        this.dm=dm;this.handler=handler;this.active=active;this.sync=sync;this.postLease=postLease;
    }
    public void register(){
        DisplayManager manager=dm.get();Handler h=handler.get();if(manager==null||h==null||listener!=null)return;
        listener=new DisplayManager.DisplayListener(){
            public void onDisplayAdded(int id){}public void onDisplayRemoved(int id){}
            public void onDisplayChanged(int id){
                Handler h=handler.get();if(id==0&&listener==this&&active.getAsBoolean()&&h!=null){
                    Runnable r=()->{if(listener==this&&active.getAsBoolean())sync.run();};
                    postLease.accept(r,0L);postLease.accept(r,120L);
                }
            }
        };
        try{manager.registerDisplayListener(listener,h);}catch(Throwable t){listener=null;}
    }
    public void unregister(){
        DisplayManager manager=dm.get();if(manager!=null&&listener!=null){
            try{manager.unregisterDisplayListener(listener);}catch(Throwable ignored){}listener=null;
        }
    }
}
