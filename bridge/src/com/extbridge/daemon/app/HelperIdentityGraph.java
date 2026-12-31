package com.extbridge.daemon.app;
import android.content.Context;
import com.extbridge.daemon.domain.HelperIdentityDomain;
import com.extbridge.daemon.repo.manager.AndroidHelperIdentityRepository;
import com.extbridge.daemon.service.HelperIdentityService;
import java.util.function.Supplier;
public final class HelperIdentityGraph {
    private HelperIdentityGraph(){}
    public static HelperIdentityService create(Supplier<Context> context,String expected){
        return new HelperIdentityService(new HelperIdentityDomain(new AndroidHelperIdentityRepository(context),expected));
    }
}
