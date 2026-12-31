package com.extbridge.daemon.app;
import com.extbridge.daemon.domain.InputTargetDomain;
import com.extbridge.daemon.repo.manager.AndroidInputEventRepository;
import java.lang.reflect.Method;
import java.util.function.Supplier;
import java.util.function.IntConsumer;
public final class InputEventGraph {
    private InputEventGraph(){}
    public static AndroidInputEventRepository create(Supplier<Object> inputManager,Supplier<Method> inject,Supplier<Method> target,IntConsumer result){
        return new AndroidInputEventRepository(inputManager,inject,target,InputTargetDomain::canAddress,result);
    }
}
