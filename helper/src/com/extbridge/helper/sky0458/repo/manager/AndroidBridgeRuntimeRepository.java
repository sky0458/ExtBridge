package com.extbridge.helper.sky0458.repo.manager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import com.extbridge.helper.sky0458.repo.BridgeRuntimeRepository;
import com.extbridge.helper.sky0458.protocol.ManifestComponents;
public final class AndroidBridgeRuntimeRepository implements BridgeRuntimeRepository<Context>{
    @FunctionalInterface public interface SplitAssign{void assign(int slot,String pkg,String cls);}
    private final Runnable remoteBlackout;
    private final SplitAssign split;
    public AndroidBridgeRuntimeRepository(Runnable remoteBlackout,SplitAssign split){this.remoteBlackout=remoteBlackout;this.split=split;}
    public void fallbackAssign(int slot,String pkg,String cls,Runnable refresh){
        new Thread(()->{split.assign(slot,pkg,cls);if(refresh!=null)refresh.run();}).start();
    }
    public void toggleRemoteBlackout(){new Thread(remoteBlackout).start();}
    public void start(Context ctx){
        try{
            Intent i=new Intent().setClassName(ctx,ManifestComponents.BRIDGE_SERVICE);
            if(Build.VERSION.SDK_INT>=26)ctx.startForegroundService(i);
            else ctx.startService(i);
        }catch(Throwable ignored){}
    }
}
