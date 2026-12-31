package com.extbridge.helper.sky0458.app;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.os.IBinder;
import android.view.ViewGroup;
import com.extbridge.helper.sky0458.controller.ui.*;
import com.extbridge.helper.sky0458.controller.components.BlackoutWindow;
import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.repo.LegacyOverlayRepository;
import com.extbridge.helper.sky0458.repo.BlackoutRepository;
import com.extbridge.helper.sky0458.service.*;
import java.util.List;
import java.util.function.Consumer;
/** Composition-only adapter of execution decisions to the actual UI rendering effect port. */
public final class OverlayUiGraph{
    private OverlayUiGraph(){}
    public static OverlayUiDependencies create(LegacyClientService<IBinder,Context,Bitmap,Rect> client,BridgeRuntimeService<Context> runtime,
        DockControlService<Context> dock,BridgeExitService<Context> exit,MirrorSettingsService<Context> mirror,
        MirrorSideService<Canvas,Context> wing,SideCaptureService<Context> side,NavigationService<? extends Context> nav,
        LauncherHostService<ViewGroup> host,OverlayCaptureHandle capture){
        return new OverlayUiDependencies(client,runtime,dock,exit,mirror,wing,side,nav,host,capture,
            ()->LegacyPollGraph.create(LegacyStatusRecord::new,LegacyTaskRecord::new,LegacySystemRecord::new,LegacyTelemetryRecord::new),
            ui->LegacyOverlayGraph.create(new LegacyOverlayRepository<LegacyStatusRecord,LegacyTaskRecord,LegacySystemRecord,LegacyTelemetryRecord>(){
                    public boolean destroyed(){return ui.destroyed();}
                    public void cache(LegacyStatusRecord status,LegacySystemRecord system,LegacyTelemetryRecord telemetry){ui.cache(status,system,telemetry);}
                    public void notifyStatus(LegacyStatusRecord status){ui.notifyStatus(status);}
                    public boolean accessibilityRunning(){return ui.accessibilityRunning();}
                    public boolean canDrawOverlays(){return ui.canDrawOverlays();}
                    public boolean blackoutActive(){return ui.blackoutActive();}
                    public void disableBlackout(){ui.disableBlackout();}
                    public void detachDesktop(){ui.detachDesktop();}
                    public MirrorSideConfig requestedMirror(LegacyStatusRecord status,boolean a11y){return ui.requestedMirror(status,a11y);}
                    public MirrorSideConfig attachedMirror(){return ui.attachedMirror();}
                    public void attachMirror(LegacyStatusRecord status,MirrorSideConfig config){ui.attachMirror(status,config);}
                    public void refreshMirror(LegacyStatusRecord status){ui.refreshMirror(status);}
                    public void syncMirrorEdge(LegacyStatusRecord status){ui.syncMirrorEdge(status);}
                    public void detachMirrorEdge(){ui.detachMirrorEdge();}
                    public void detachMirror(){ui.detachMirror();}
                    public int attachedDesktopId(){return ui.attachedDesktopId();}
                    public boolean observedAccessibility(){return ui.observedAccessibility();}
                    public int overlayDpi(){return ui.overlayDpi();}
                    public int overlayWidth(){return ui.overlayWidth();}
                    public int overlayHeight(){return ui.overlayHeight();}
                    public void attachDesktop(LegacyStatusRecord status){ui.attachDesktop(status);}
                    public void resizeDesktop(LegacyStatusRecord status){ui.resizeDesktop(status);}
                    public boolean inLauncherHost(){return ui.inLauncherHost();}
                    public void setLauncherHome(boolean value){ui.setLauncherHome(value);}
                    public void refreshDesktopControls(LegacyStatusRecord status,List<LegacyTaskRecord> tasks){ui.refreshDesktopControls(status,tasks);}
            }),
            ui->BlackoutGraph.create(new BlackoutRepository(){
                    public boolean active(){return ui.active();}
                    public boolean viewPresent(){return ui.viewPresent();}
                    public LegacyStatusRecord status(){return ui.status();}
                    public boolean attachView(){return ui.attachView();}
                    public void setActive(boolean active){ui.setActive(active);}
                    public void removeView(){ui.removeView();}
                    public void updateUi(){ui.updateUi();}
                    public void notifyUnavailable(){ui.notifyUnavailable();}
                    public void notifyPermissionRequired(){ui.notifyPermissionRequired();}
                    public void scheduleDim(boolean on,Consumer<Boolean> resultOnUi){ui.scheduleDim(on,resultOnUi);}
                    public void requestPoll(){ui.requestPoll();}
            }),
            (c,a,d,h,restore)->{
                BlackoutWindow window=new BlackoutWindow(c,a,d,h,restore);
                return new BlackoutWindowHandle(){
                    public boolean present(){return window.present();}
                    public boolean attach(){return window.attach();}
                    public void remove(){window.remove();}
                };
            },
            LocalAudioGraph::create,LocalMetricsGraph::create,PackagePresentationGraph::create,MirrorPreferencesGraph::create);
    }
}
