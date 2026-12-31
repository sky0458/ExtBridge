package com.extbridge.daemon.app;
import com.extbridge.daemon.domain.PointerMotionDomain;
import com.extbridge.daemon.repo.PointerRuntimeRepository;
import com.extbridge.daemon.service.PointerMotionService;
public final class PointerMotionGraph {
    private PointerMotionGraph(){}
    public static PointerMotionService create(PointerRuntimeRepository runtime){return new PointerMotionService(new PointerMotionDomain(runtime));}
}
