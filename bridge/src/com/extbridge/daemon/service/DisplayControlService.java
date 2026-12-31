package com.extbridge.daemon.service;
import com.extbridge.daemon.domain.DisplayLeaseDomain;
import com.extbridge.daemon.model.RemoteCatalog;
public final class DisplayControlService {
    private final DisplayLeaseDomain domain;
    public DisplayControlService(DisplayLeaseDomain domain){this.domain=domain;}
    public RemoteCatalog snapshot(){return domain.snapshot();}
    public boolean select(long epoch,int id,long generation){return domain.select(epoch,id,generation);}
    public boolean suspend(long epoch){return domain.suspend(epoch);}
}
