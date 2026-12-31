package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.DiscoveryEndpoints;
import com.extbridge.helper.sky0458.repo.DiscoveryRepository;
import java.util.function.Consumer;

/** A pairing-notification owner may keep observation alive without a UI subscriber. */
public final class DiscoveryDomain {
    private final DiscoveryRepository repo;
    public DiscoveryDomain(DiscoveryRepository repo){this.repo=repo;}
    public DiscoveryEndpoints snapshot(){return repo.snapshot();}
    public boolean started(){return repo.started();}
    public void start(Consumer<DiscoveryEndpoints> observer){repo.start(observer);}
    public void stopIfIdle(boolean notificationOwnsDiscovery){
        if(notificationOwnsDiscovery)repo.clearObserver();else repo.stop();
    }
    public void stop(){repo.stop();}
}
