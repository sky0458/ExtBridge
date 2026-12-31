package com.extbridge.daemon.app;
import android.content.Context;
import com.extbridge.daemon.domain.TaskAuthorityDomain;
import com.extbridge.daemon.repo.manager.AndroidTaskAuthorityRepository;
import com.extbridge.daemon.service.TaskAuthorityService;
import java.util.function.Supplier;
import java.util.function.IntSupplier;
public final class TaskAuthorityGraph{
    private TaskAuthorityGraph(){}
    public static TaskAuthorityService create(Supplier<Context> ctx,Supplier<Object> atm,IntSupplier uid,IntSupplier display){
        return new TaskAuthorityService(new TaskAuthorityDomain(new AndroidTaskAuthorityRepository(ctx,atm,uid,display)));
    }
}
