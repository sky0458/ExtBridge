package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.LocalActivationDomain;
public final class LocalActivationService {
    private final LocalActivationDomain domain;
    public LocalActivationService(LocalActivationDomain domain){this.domain=domain;}
    public boolean allowed(String address){return domain.allowed(address);}
    public String localIpv4(){return domain.localIpv4();}
}
