package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.model.DiscoveryEndpoints;
import com.extbridge.helper.sky0458.domain.DiscoveryDomain;
import java.util.function.Consumer;
public final class DiscoveryService {
    private final DiscoveryDomain domain;
    public DiscoveryService(DiscoveryDomain domain){this.domain=domain;}
    public DiscoveryEndpoints snapshot(){return domain.snapshot();}
    public boolean started(){return domain.started();}
    public void start(Consumer<DiscoveryEndpoints> observer){domain.start(observer);}
    public void stopIfIdle(boolean owns){domain.stopIfIdle(owns);}
    public void stop(){domain.stop();}
}
