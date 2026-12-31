package com.extbridge.daemon.app;
import android.content.Context;
import java.lang.reflect.Method;
import java.util.function.Supplier;
import com.extbridge.daemon.repo.TaskActionRuntimeRepository;
import com.extbridge.daemon.repo.manager.AndroidTaskActionPlatform;
import com.extbridge.daemon.domain.TaskActionDomain;
import com.extbridge.daemon.service.TaskActionService;
public final class TaskActionGraph{
    private TaskActionGraph(){}
    public static TaskActionService create(TaskActionRuntimeRepository runtime,Supplier<Context> ctx,Supplier<Object> atm,Supplier<Method> start){
        return new TaskActionService(new TaskActionDomain(runtime,new AndroidTaskActionPlatform(ctx,atm,start)));
    }
}
