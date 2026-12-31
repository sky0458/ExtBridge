package com.extbridge.daemon.app;
import java.util.function.*;
import com.extbridge.daemon.domain.TaskWindowDomain;
import com.extbridge.daemon.repo.manager.AndroidTaskWindowRepository;
import com.extbridge.daemon.service.TaskWindowService;
public final class TaskWindowGraph{
    private TaskWindowGraph(){}
    public static TaskWindowService create(Supplier<Object> atm,IntSupplier id,Function<String[],String> shell){
        return new TaskWindowService(new TaskWindowDomain(new AndroidTaskWindowRepository(atm,id,shell)));
    }
}
