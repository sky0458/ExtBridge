package com.extbridge.daemon.app;
import android.content.Context;
import java.lang.reflect.Method;
import java.util.function.*;
import com.extbridge.daemon.repo.SplitRuntimeRepository;
import com.extbridge.daemon.repo.manager.AndroidSplitPlatformRepository;
import com.extbridge.daemon.domain.SplitDesktopDomain;
import com.extbridge.daemon.service.SplitDesktopService;
public final class SplitDesktopGraph{
    private SplitDesktopGraph(){}
    public static SplitDesktopService create(Supplier<Context> ctx,Supplier<Object> atm,Supplier<Method> start,IntSupplier id,SplitRuntimeRepository runtime){
        return new SplitDesktopService(new SplitDesktopDomain(runtime,new AndroidSplitPlatformRepository(ctx,atm,start,id)));
    }
}
