package com.extbridge.daemon.app;
import com.extbridge.daemon.domain.KeyboardDomain;
import com.extbridge.daemon.repo.KeyboardRuntimeRepository;
import com.extbridge.daemon.service.KeyboardService;
public final class KeyboardGraph{
    private KeyboardGraph(){}
    public static KeyboardService create(KeyboardRuntimeRepository runtime){return new KeyboardService(new KeyboardDomain(runtime));}
}
