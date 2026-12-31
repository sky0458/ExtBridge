package com.extbridge.daemon.app;

import com.extbridge.daemon.domain.LegacyRestoreDomain;
import com.extbridge.daemon.repo.LegacyRestoreRepository;
import com.extbridge.daemon.service.LegacyRestoreService;
public final class LegacyRestoreGraph {
    private LegacyRestoreGraph(){}
    public static LegacyRestoreService create(LegacyRestoreRepository repo){
        return new LegacyRestoreService(new LegacyRestoreDomain(repo));
    }
}
