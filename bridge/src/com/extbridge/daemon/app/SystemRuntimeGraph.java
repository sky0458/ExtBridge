package com.extbridge.daemon.app;
import android.content.Context;
import java.lang.reflect.Method;
import java.util.function.*;
import com.extbridge.daemon.domain.SystemRuntimeDomain;
import com.extbridge.daemon.service.SystemRuntimeService;
import com.extbridge.daemon.repo.manager.AndroidSystemRuntimeRepository;
public final class SystemRuntimeGraph {
    private SystemRuntimeGraph(){}
    public static SystemRuntimeService create(Supplier<Context> context,Supplier<Object> atm,Supplier<Method> start,IntSupplier displayId,
            IntSupplier verifiedUid,BooleanSupplier dimmed,IntPredicate dim,Function<String[],String> shell){
        return new SystemRuntimeService(new SystemRuntimeDomain(new AndroidSystemRuntimeRepository(context,atm,start,displayId,verifiedUid,dimmed,dim,shell)));
    }
}
