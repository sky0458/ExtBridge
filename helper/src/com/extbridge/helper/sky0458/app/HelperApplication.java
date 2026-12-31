package com.extbridge.helper.sky0458.app;

import android.app.Application;
import android.content.Context;
import com.extbridge.helper.sky0458.controller.BridgeClient;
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
            new com.extbridge.helper.sky0458.repo.manager.AndroidBridgeRuntimeRepository(()->client.execSysAction(6,-1,null),
                (slot,pkg,cls)->client.splitActionDetailed(slot==0?1:2,-1,pkg,cls,new com.extbridge.helper.sky0458.model.LegacySplitRecord()))));
        com.extbridge.helper.sky0458.controller.BridgeRuntimeEntry.install(runtime);
        MirrorSettingsService<Context> mirrorSettings=new MirrorSettingsService<>(MirrorPreferencesGraph::create,
            new com.extbridge.helper.sky0458.domain.MirrorWidgetEffectsDomain<>(
                new com.extbridge.helper.sky0458.repo.manager.AndroidMirrorWidgetEffectsRepository(runtime::deleteHostedWidget,runtime::refreshPreferences)));
        com.extbridge.helper.sky0458.controller.MirrorSettingsEntry.install(mirrorSettings);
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

        com.extbridge.helper.sky0458.controller.CapturedPointerController pointer=CapturedInputGraph.create(runtime::captureSettings);
        com.extbridge.helper.sky0458.controller.CapturedPointerEntry.install(pointer,runtime::noteCapturedPointer);
        com.extbridge.helper.sky0458.controller.ui.OverlayCaptureHandle overlayCapture=new com.extbridge.helper.sky0458.controller.ui.OverlayCaptureHandle(){
            public void reset(){pointer.reset();}
            public boolean current(long token){return pointer.current(token);}
            public boolean handle(android.view.MotionEvent event,java.util.concurrent.ExecutorService io,java.util.function.LongConsumer exit){
                if(event==null||io==null||io.isShutdown())return false;
                runtime.noteCapturedPointer();return pointer.handle(event,io,exit);
            }
        };

        SideCaptureService<Context> side=new SideCaptureService<>(new com.extbridge.helper.sky0458.domain.SideCaptureDomain<>(
            new com.extbridge.helper.sky0458.repo.manager.AndroidSideCaptureRepository(()->client.sendCapturedMirrorMouse(5,0f,0f,0f))));
        com.extbridge.helper.sky0458.controller.SideMouseCaptureEntry.install(side);
        ShizukuAccessService<Context> shizuku=new ShizukuAccessService<>(new com.extbridge.helper.sky0458.domain.ShizukuAccessDomain<>(new com.extbridge.helper.sky0458.repo.manager.activation.AndroidShizukuAccessRepository()));
        ActivationFacadeService<Context> activation=new ActivationFacadeService<>(new ActivationFacadeService.Dependencies<Context>(){
            public ActivationRunService activation(){return ActivationGraph.create();}
            public LocalActivationService local(){return ActivationGraph.localNetwork();}
            public DiscoveryService discovery(Context ctx){return ActivationGraph.discovery(ctx);}
            public ActivationFlowService flow(Context ctx,Supplier<DiscoveryEndpoints> endpoints,Runnable connected,Runnable check){return ActivationGraph.flow(ctx,endpoints,connected,check);}
            public ActivationPreferencesService preferences(Context ctx){return ActivationGraph.preferences(ctx);}
            public ActivationUtilityService<Context> utility(){
                return new ActivationUtilityService<>(new com.extbridge.helper.sky0458.domain.ActivationUtilityDomain<>(new com.extbridge.helper.sky0458.repo.manager.activation.AndroidActivationUtilityRepository()));
            }
        },new com.extbridge.helper.sky0458.domain.ActivationUiDomain<>(new com.extbridge.helper.sky0458.repo.manager.activation.AndroidActivationUiRepository()));
        BridgeExitService<Context> exit=new BridgeExitService<>(new com.extbridge.helper.sky0458.domain.BridgeExitDomain<>(
            new com.extbridge.helper.sky0458.repo.manager.AndroidBridgeExitRepository(()->runtime.setStopping(true),side::finishActive,
                runtime::runningContext,runtime::runningHooks,activation::killLocalAdbServerAsync,()->client.getService()!=null,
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
                    ()->client.readStatus(new com.extbridge.helper.sky0458.model.LegacyStatusRecord()).connected))),activation);
        NavigationService<com.extbridge.helper.sky0458.controller.NavAssistEntry> nav=new NavigationService<>(
            new com.extbridge.helper.sky0458.domain.NavigationDomain<>());
        com.extbridge.helper.sky0458.controller.NavAssistEntry.install(nav);
        LauncherHostService<android.view.ViewGroup> launcherHost=new LauncherHostService<>(
            new com.extbridge.helper.sky0458.domain.LauncherHostDomain<>(),runtime::overlayHostChanged);
        com.extbridge.helper.sky0458.controller.LauncherHostEntry.install(launcherHost);
        com.extbridge.helper.sky0458.controller.LauncherEntry.install(new LauncherService<>(
            new com.extbridge.helper.sky0458.domain.LauncherDomain<>(new com.extbridge.helper.sky0458.repo.manager.AndroidLauncherRepository(
                new com.extbridge.helper.sky0458.repo.LauncherRepository.Backend<android.app.Activity,android.graphics.Bitmap,android.view.ViewGroup>(){
                    public com.extbridge.helper.sky0458.model.LegacyStatusRecord status(){return client.readStatus(new com.extbridge.helper.sky0458.model.LegacyStatusRecord());}
                    public boolean binderConnected(){return client.getService()!=null;}
                    public void requestBinder(android.app.Activity ctx){client.requestBinder(ctx);}
                    public void onBinder(Runnable r){client.setOnBinderReady(r);}
                    public void removeBinder(Runnable r){client.removeOnBinderReady(r);}
                    public void start(android.app.Activity ctx){runtime.ensureStarted(ctx);}
                    public void dockHidden(boolean v){runtime.dockHidden(v);}
                    public void setHost(android.view.ViewGroup h,int d){launcherHost.set(h,d);}
                    public void clearHost(android.view.ViewGroup h){launcherHost.clear(h);}
                    public void hostTouch(float x,float y){runtime.hostTouch(x,y);}
                    public boolean accessibilityRunning(){return nav.running();}
                    public void assignSplit(int slot,int tid,String pkg,String cls){runtime.assignSplit(slot,tid,pkg,cls);}
                    public boolean launchComponent(String p,String c){return client.launchComponent(p,c);}
                    public int prepareAppLaunch(String p){return client.prepareAppLaunch(p);}
                    public android.graphics.Bitmap wallpaper(boolean force){return client.getWallpaperBitmap(force);}
                    public java.util.Map<String,Integer> modes(){return client.getAllAppModes();}
                    public void setMode(String p,int m,boolean restart){client.setAppMode(p,m,restart);}
                    public void resetModes(){client.resetAllAppModes();}
                }))));

        com.extbridge.helper.sky0458.controller.BridgeProviderEntry.install(new ProviderCommandService<>(
            new com.extbridge.helper.sky0458.domain.ProviderCommandDomain<>(
                new com.extbridge.helper.sky0458.repo.manager.AndroidProviderCommandRepository(
                    runtime::stopping,client::setBinder,runtime::ensureStarted,runtime::refresh,runtime::edgeCapture,BridgeClient.BINDER_DESC))));
        OnboardingService<Context> onboarding=new OnboardingService<>(new com.extbridge.helper.sky0458.domain.OnboardingDomain<>(
            new com.extbridge.helper.sky0458.repo.manager.AndroidCorePermissionsRepository(nav::running),
            new com.extbridge.helper.sky0458.repo.database.AndroidOnboardingPreferences()));
        AppRulesService<Context,android.graphics.drawable.Drawable> appRules=new AppRulesService<>(new com.extbridge.helper.sky0458.domain.AppRulesDomain<>(
            new com.extbridge.helper.sky0458.repo.manager.AndroidAppRulesRepository(client::getAllAppModes)));
        WidgetCatalogService<Context,android.appwidget.AppWidgetProviderInfo,android.graphics.drawable.Drawable,android.appwidget.AppWidgetHost> widgets=
            new WidgetCatalogService<>(new com.extbridge.helper.sky0458.domain.WidgetCatalogDomain<>(new com.extbridge.helper.sky0458.repo.manager.AndroidWidgetCatalogRepository()));
        com.extbridge.helper.sky0458.controller.BridgeOverlayEntry.install(OverlayUiGraph.create(
            client,runtime,dock,exit,mirrorSettings,wing,side,nav,launcherHost,overlayCapture));
        com.extbridge.helper.sky0458.controller.MainEntry.install(new com.extbridge.helper.sky0458.controller.ui.MainUiDependencies(
            client,runtime,dock,exit,mirrorSettings,activation,shizuku,onboarding,appRules,widgets,new MonitorRecommendationService(),UiThemeGraph::create,
            activity->{
                com.extbridge.helper.sky0458.controller.OutputController chooser=OutputGraph.create(activity);
                return new com.extbridge.helper.sky0458.controller.ui.OutputChooserHandle(){
                    public void start(){chooser.start();}
                    public void stop(){chooser.stop();}
                    public void openChooser(){chooser.openChooser();}
                    public void close(){chooser.close();}
                };
            }));
    }
}
