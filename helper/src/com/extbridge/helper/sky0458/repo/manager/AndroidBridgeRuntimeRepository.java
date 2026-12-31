package com.extbridge.helper.sky0458.repo.manager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import com.extbridge.helper.sky0458.repo.BridgeRuntimeRepository;
import com.extbridge.helper.sky0458.protocol.ManifestComponents;
public final class AndroidBridgeRuntimeRepository implements BridgeRuntimeRepository<Context>{
    public void start(Context ctx){
        try{
            Intent i=new Intent().setClassName(ctx,ManifestComponents.BRIDGE_SERVICE);
            if(Build.VERSION.SDK_INT>=26)ctx.startForegroundService(i);
            else ctx.startService(i);
        }catch(Throwable ignored){}
    }
}
