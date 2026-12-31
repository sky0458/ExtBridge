package com.extbridge.daemon.domain;
import com.extbridge.common.domain.DisplayCatalog;
import com.extbridge.daemon.model.RemoteCatalog;
import com.extbridge.daemon.repo.LegacyOutputRepository;

public final class DisplayLeaseDomain {
    private final long epoch;
    private final DisplayCatalog catalog;
    private final LegacyOutputRepository engine;
    public DisplayLeaseDomain(long epoch,DisplayCatalog catalog,LegacyOutputRepository engine){
        this.epoch=epoch;this.catalog=catalog;this.engine=engine;
    }
    public RemoteCatalog snapshot(){
        return new RemoteCatalog(epoch,engine.activeId(),engine.suspended(),engine.ownedIds(),catalog.refresh());
    }
    public boolean select(long requestEpoch,int id,long generation){
        if(requestEpoch!=epoch||!engine.selectionAllowed())return false;
        catalog.refresh();
        if(!catalog.select(id,generation))return false;
        engine.requestSelectedLegacy();return true;
    }
    public boolean suspend(long requestEpoch){
        if(requestEpoch!=epoch)return false;
        catalog.suspend();engine.suspendLegacy();return true;
    }
}
