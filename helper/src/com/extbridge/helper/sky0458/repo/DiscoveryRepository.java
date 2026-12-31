package com.extbridge.helper.sky0458.repo;
import com.extbridge.helper.sky0458.model.DiscoveryEndpoints;
import java.util.function.Consumer;
public interface DiscoveryRepository {
    DiscoveryEndpoints snapshot();
    boolean started();
    void start(Consumer<DiscoveryEndpoints> observer);
    void clearObserver();
    void stop();
}
