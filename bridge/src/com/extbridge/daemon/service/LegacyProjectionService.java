package com.extbridge.daemon.service;

import com.extbridge.daemon.domain.LegacyProjectionDomain;
public final class LegacyProjectionService {
    private final LegacyProjectionDomain domain;
    public LegacyProjectionService(LegacyProjectionDomain domain){this.domain=domain;}
    public void update(int extId,boolean sizeChanged,boolean fpsChanged){domain.update(extId,sizeChanged,fpsChanged);}
}
