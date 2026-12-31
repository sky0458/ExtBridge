package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.repo.DockControlRepository;
public final class DockControlDomain<C>{
    private final DockControlRepository<C> repo;
    public DockControlDomain(DockControlRepository<C> repo){this.repo=repo;}
    public boolean enabled(C ctx){Boolean live=repo.liveValue();return live!=null?live:ctx==null||repo.preference(ctx);}
    public void set(C ctx,boolean enabled){if(ctx!=null)repo.write(ctx,enabled);repo.apply(enabled);}
}
