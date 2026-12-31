package com.extbridge.helper.sky0458.app;

import android.app.Application;
import android.content.Context;
import com.extbridge.helper.sky0458.controller.BridgeClient;
import com.extbridge.helper.sky0458.controller.AdbBootstrap;
import com.extbridge.helper.sky0458.controller.ShizukuBootstrap;
import com.extbridge.helper.sky0458.service.*;
import com.extbridge.helper.sky0458.model.DiscoveryEndpoints;
import java.util.function.Supplier;
import com.extbridge.helper.sky0458.domain.LegacyClientDomain;
import com.extbridge.helper.sky0458.repo.manager.AndroidLegacyClientRepository;
import com.extbridge.helper.sky0458.service.LegacyClientService;

/** Install the actual typed client before Android creates the app's providers. */
public final class HelperApplication extends Application {
    @Override protected void attachBaseContext(Context base){
        super.attachBaseContext(base);
        LegacyClientService<android.os.IBinder,Context,android.graphics.Bitmap,android.graphics.Rect> client=
            new LegacyClientService<>(new LegacyClientDomain<>(new AndroidLegacyClientRepository()));
        BridgeClient.install(client);
        BridgeRuntimeService<Context> runtime=new BridgeRuntimeService<>(new com.extbridge.helper.sky0458.domain.BridgeRuntimeDomain<>(
            new com.extbridge.helper.sky0458.repo.manager.AndroidBridgeRuntimeRepository()));
        com.extbridge.helper.sky0458.controller.BridgeRuntimeEntry.install(runtime);
        com.extbridge.helper.sky0458.controller.CapturedPointerEntry.install(CapturedInputGraph.create(runtime::captureSettings),runtime::noteCapturedPointer);
        com.extbridge.helper.sky0458.controller.SideMouseCaptureEntry.install(new SideCaptureService<>(
            new com.extbridge.helper.sky0458.domain.SideCaptureDomain<>(
                new com.extbridge.helper.sky0458.repo.manager.AndroidSideCaptureRepository(()->client.sendCapturedMirrorMouse(5,0f,0f,0f)))));
        com.extbridge.helper.sky0458.controller.AdbPairingReceiverEntry.install(new PairNotificationService<>(
            new com.extbridge.helper.sky0458.domain.PairNotificationDomain<>(
                new com.extbridge.helper.sky0458.repo.manager.activation.AndroidPairNotificationRepository(runtime::ensureStarted,
                    ()->client.readStatus(new com.extbridge.helper.sky0458.model.LegacyStatusRecord()).connected))));
        com.extbridge.helper.sky0458.controller.NavAssistEntry.install(new NavigationService<>(
            new com.extbridge.helper.sky0458.domain.NavigationDomain<>()));
        com.extbridge.helper.sky0458.controller.BridgeProviderEntry.install(new ProviderCommandService<>(
            new com.extbridge.helper.sky0458.domain.ProviderCommandDomain<>(
                new com.extbridge.helper.sky0458.repo.manager.AndroidProviderCommandRepository(
                    runtime::stopping,client::setBinder,runtime::ensureStarted,runtime::refresh,runtime::edgeCapture,BridgeClient.BINDER_DESC))));
        ShizukuBootstrap.install(new ShizukuAccessService<>(new com.extbridge.helper.sky0458.domain.ShizukuAccessDomain<>(new com.extbridge.helper.sky0458.repo.manager.activation.AndroidShizukuAccessRepository())));
        AdbBootstrap.install(new AdbBootstrap.Dependencies(){
            public ActivationRunService activation(){return ActivationGraph.create();}
            public LocalActivationService local(){return ActivationGraph.localNetwork();}
            public DiscoveryService discovery(Context ctx){return ActivationGraph.discovery(ctx);}
            public ActivationFlowService flow(Context ctx,Supplier<DiscoveryEndpoints> endpoints,Runnable connected,Runnable check){return ActivationGraph.flow(ctx,endpoints,connected,check);}
            public ActivationPreferencesService preferences(Context ctx){return ActivationGraph.preferences(ctx);}
            public ActivationUtilityService<Context> utility(){
                return new ActivationUtilityService<>(new com.extbridge.helper.sky0458.domain.ActivationUtilityDomain<>(new com.extbridge.helper.sky0458.repo.manager.activation.AndroidActivationUtilityRepository()));
            }
        });
    }
}
