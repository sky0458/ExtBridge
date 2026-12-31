package com.extbridge.helper.sky0458.app;
import com.extbridge.helper.sky0458.domain.ActivationAttemptDomain;
import com.extbridge.helper.sky0458.service.ActivationRunService;
import java.util.concurrent.Executors;
public final class ActivationGraph {
    private ActivationGraph(){}
    public static com.extbridge.helper.sky0458.service.LocalActivationService localNetwork(){
        return new com.extbridge.helper.sky0458.service.LocalActivationService(new com.extbridge.helper.sky0458.domain.LocalActivationDomain(new com.extbridge.helper.sky0458.repo.manager.activation.LocalNetworkRepository()));
    }
    public static com.extbridge.helper.sky0458.service.ActivationFlowService flow(android.content.Context ctx,
            java.util.function.Supplier<com.extbridge.helper.sky0458.model.DiscoveryEndpoints> endpoints,Runnable connected,Runnable check) {
        com.extbridge.helper.sky0458.repo.PrivilegedActivationRepository repo=
            new com.extbridge.helper.sky0458.repo.manager.activation.AndroidActivationRepository(ctx,endpoints,connected,check,
                new com.extbridge.helper.sky0458.repo.database.AndroidActivationPreferences(ctx),
                ()->com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.requestBinder(ctx),
                ()->com.extbridge.helper.sky0458.repo.manager.LegacyStatusRepository.read(new com.extbridge.helper.sky0458.model.LegacyStatusRecord()).connected);
        return new com.extbridge.helper.sky0458.service.ActivationFlowService(
            new com.extbridge.helper.sky0458.domain.WirelessActivationDomain(repo),
            new com.extbridge.helper.sky0458.domain.PrivilegedActivationDomain(repo));
    }
    public static com.extbridge.helper.sky0458.service.DiscoveryService discovery(android.content.Context ctx){
        return new com.extbridge.helper.sky0458.service.DiscoveryService(new com.extbridge.helper.sky0458.domain.DiscoveryDomain(
            new com.extbridge.helper.sky0458.repo.manager.activation.MdnsDiscoveryRepository(ctx)));
    }
    public static com.extbridge.helper.sky0458.service.ActivationPreferencesService preferences(android.content.Context ctx){
        return new com.extbridge.helper.sky0458.service.ActivationPreferencesService(new com.extbridge.helper.sky0458.domain.ActivationPreferencesDomain(
            new com.extbridge.helper.sky0458.repo.database.AndroidActivationPreferences(ctx)));
    }
    public static ActivationRunService create(){
        return new ActivationRunService(new ActivationAttemptDomain(),Executors.newSingleThreadExecutor(r->new Thread(r,"ExtActivation")));
    }
}
