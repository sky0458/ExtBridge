package com.extbridge.daemon.service;

import com.extbridge.daemon.domain.LegacyRestoreDomain;
public final class LegacyRestoreService {
    private final LegacyRestoreDomain domain;
    public LegacyRestoreService(LegacyRestoreDomain domain){this.domain=domain;}
    public void cleanup(boolean unbindWm){domain.cleanup(unbindWm);}
}
