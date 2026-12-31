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
            new com.extbridge.helper.sky0458.repo.manager.AndroidBridgeRuntimeRepository(()->client.execSysAction(6,-1,null))));
        com.extbridge.helper.sky0458.controller.BridgeRuntimeEntry.install(runtime);
        com.extbridge.helper.sky0458.controller.TouchpadEntry.install(new TouchpadService<>(
            new com.extbridge.helper.sky0458.domain.TouchpadDomain<>(new com.extbridge.helper.sky0458.repo.manager.AndroidTouchpadRepository(
                new com.extbridge.helper.sky0458.repo.TouchpadRepository.Backend<Context>(){
                    public int theme(Context ctx){return UiThemeGraph.create(ctx).get();}
                    public void start(Context ctx){runtime.ensureStarted(ctx);}
                    public void refresh(Context ctx){runtime.refresh(ctx);}
                    public boolean binderConnected(){return client.getService()!=null;}
                    public void requestBinder(Context ctx){client.requestBinder(ctx);}
                    public void onBinder(Runnable r){client.setOnBinderReady(r);}
                    public void removeBinder(Runnable r){client.removeOnBinderReady(r);}
                    public com.extbridge.helper.sky0458.model.LegacyStatusRecord status(){return client.readStatus(new com.extbridge.helper.sky0458.model.LegacyStatusRecord());}
                    public int[] mouse(int t,float a,float b){return client.sendMouse(t,a,b);}
                    public void key(int c,int m){client.sendKey(c,m);}
                    public void ascii(String t){client.sendAscii(t);}
                    public void paste(boolean ctrl){client.sendPaste(ctrl);}
                    public int toggleInput(){return client.toggleInput();}
                    public void back(){client.sendBack();}
                    public void home(){client.relaunchLauncher();}
                    public void moveCursor(float x,float y,boolean p){runtime.moveCursor(x,y,p);}
                    public int rightClick(int x,int y){return runtime.rightClickTarget(x,y);}
                    public boolean blackoutActive(){return runtime.blackoutActive();}
                    public void toggleBlackout(Context ctx){runtime.toggleBlackout(ctx);}
                }))));

        com.extbridge.helper.sky0458.controller.CapturedPointerEntry.install(CapturedInputGraph.create(runtime::captureSettings),runtime::noteCapturedPointer);
        SideCaptureService<Context> side=new SideCaptureService<>(new com.extbridge.helper.sky0458.domain.SideCaptureDomain<>(
            new com.extbridge.helper.sky0458.repo.manager.AndroidSideCaptureRepository(()->client.sendCapturedMirrorMouse(5,0f,0f,0f))));
        com.extbridge.helper.sky0458.controller.SideMouseCaptureEntry.install(side);
        BridgeExitService<Context> exit=new BridgeExitService<>(new com.extbridge.helper.sky0458.domain.BridgeExitDomain<>(
            new com.extbridge.helper.sky0458.repo.manager.AndroidBridgeExitRepository(()->runtime.setStopping(true),side::finishActive,
                runtime::runningContext,runtime::runningHooks,AdbBootstrap::killLocalAdbServerAsync,()->client.getService()!=null,
                client::shutdownDaemon,com.extbridge.helper.sky0458.protocol.ManifestComponents.CONTROL_NOTIFICATION_ID)));
        com.extbridge.helper.sky0458.controller.BridgeExitEntry.install(exit);
        DockControlService<Context> dock=new DockControlService<>(new com.extbridge.helper.sky0458.domain.DockControlDomain<>(
            new com.extbridge.helper.sky0458.repo.manager.AndroidDockControlRepository(runtime::runningHooks,
                ctx->MirrorPreferencesGraph.create(ctx).dock(),(ctx,enabled)->MirrorPreferencesGraph.create(ctx).dock(enabled))));
        com.extbridge.helper.sky0458.controller.DockControlEntry.install(dock);
        MirrorSideService<android.graphics.Canvas,Context> wing=new MirrorSideService<>(new com.extbridge.helper.sky0458.domain.MirrorSideDomain<>(
            new com.extbridge.helper.sky0458.repo.manager.AndroidMirrorSideRepository(
                ctx->new com.extbridge.helper.sky0458.model.MirrorSideTheme(MirrorPreferencesGraph.create(ctx).theme(),MirrorPreferencesGraph.create(ctx).customBg()),
                ()->client.readStatus(new com.extbridge.helper.sky0458.model.LegacyStatusRecord()).mirrorSideMode,
                client::setMirrorSideMode,client::setMirrorMode,runtime::refresh,client::sendSideTouch)));
        com.extbridge.helper.sky0458.controller.MirrorWingEntry.install(wing);
        com.extbridge.helper.sky0458.controller.SideControlEntry.install(wing);
        com.extbridge.helper.sky0458.controller.ControlReceiverEntry.install(new ControlCommandService<>(
            new com.extbridge.helper.sky0458.domain.ControlCommandDomain<>(
                new com.extbridge.helper.sky0458.repo.manager.AndroidControlCommandRepository(BridgeClient.BINDER_DESC,runtime::stopping,
                    client::setBinder,runtime::ensureStarted,runtime::refresh,exit::exit,dock::enabled,dock::set,
                    client::toggleInput,client::rebuild,client::relaunchLauncher,client::setMirrorSideMode,client::setMirrorMode,client::setRotation,
                    (action,arg,pkg,cls)->client.splitActionDetailed(action,arg,pkg,cls,new com.extbridge.helper.sky0458.model.LegacySplitRecord())))),
            com.extbridge.helper.sky0458.controller.components.DisplayUiText::mirrorSideModeLabel);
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
