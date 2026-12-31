package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.BlackoutDomain;
public final class BlackoutService {
    private final BlackoutDomain domain;
    public BlackoutService(BlackoutDomain domain){this.domain=domain;}
    public void set(boolean on){domain.set(on);}
}
