package com.extbridge.daemon.service;
import com.extbridge.daemon.domain.HelperIdentityDomain;
public final class HelperIdentityService {
    private final HelperIdentityDomain domain;
    public HelperIdentityService(HelperIdentityDomain domain){this.domain=domain;}
    public int verifiedUid(){return domain.verifiedUid();}
}
