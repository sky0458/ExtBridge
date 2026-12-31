package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.DockControlDomain;
public final class DockControlService<C>{
    private final DockControlDomain<C> domain;
    public DockControlService(DockControlDomain<C> domain){this.domain=domain;}
    public boolean enabled(C ctx){return domain.enabled(ctx);}
    public void set(C ctx,boolean v){domain.set(ctx,v);}
}
