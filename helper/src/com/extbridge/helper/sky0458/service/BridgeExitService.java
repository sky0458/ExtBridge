package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.BridgeExitDomain;
public final class BridgeExitService<C>{
    private final BridgeExitDomain<C> domain;
    public BridgeExitService(BridgeExitDomain<C> d){domain=d;}
    public void exit(C context){domain.exit(context);}
}
