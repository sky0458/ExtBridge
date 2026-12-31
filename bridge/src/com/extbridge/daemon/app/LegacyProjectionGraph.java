package com.extbridge.daemon.app;

import com.extbridge.daemon.domain.LegacyProjectionDomain;
import com.extbridge.daemon.repo.LegacyProjectionRepository;
import com.extbridge.daemon.service.LegacyProjectionService;
public final class LegacyProjectionGraph {
    private LegacyProjectionGraph(){}
    public static LegacyProjectionService create(LegacyProjectionRepository repo){
        return new LegacyProjectionService(new LegacyProjectionDomain(repo));
    }
}
