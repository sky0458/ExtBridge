package com.extbridge.helper.sky0458.controller.ui;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.IBinder;
import android.view.ViewGroup;
import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.service.*;
import java.util.function.*;
/** Actual Helper UI composition inputs. The controller never constructs repository implementations. */
public final class OverlayUiDependencies{
    @FunctionalInterface public interface BlackoutFactory{
        BlackoutWindowHandle create(Context c,Supplier<Context> a,Supplier<DisplayManager> d,Supplier<Handler> h,Runnable restore);
    }
    public final LegacyClientService<IBinder,Context,Bitmap,Rect> client;
    public final BridgeRuntimeService<Context> runtime;
    public final DockControlService<Context> dock;
    public final BridgeExitService<Context> exit;
    public final MirrorSettingsService<Context> mirror;
    public final MirrorSideService<Canvas,Context> wing;
    public final SideCaptureService<Context> side;
    public final NavigationService<? extends Context> nav;
    public final LauncherHostService<ViewGroup> launcherHost;
    public final OverlayCaptureHandle pointer;
    public final Supplier<LegacyPollService<LegacyStatusRecord,LegacyTaskRecord,LegacySystemRecord,LegacyTelemetryRecord>> poll;
    public final Function<LegacyOverlayEffects,LegacyOverlayService<LegacyStatusRecord,LegacyTaskRecord,LegacySystemRecord,LegacyTelemetryRecord>> overlay;
    public final Function<BlackoutViewEffects,BlackoutService> blackout;
    public final BlackoutFactory blackoutWindow;
    public final Function<Context,LocalAudioService> audio;
    public final Function<Context,LocalMetricsService> metrics;
    public final Function<Context,PackagePresentationService<PackageManager,Drawable>> packages;
    public final Function<Context,MirrorPreferencesService> prefs;
    public OverlayUiDependencies(LegacyClientService<IBinder,Context,Bitmap,Rect> client,BridgeRuntimeService<Context> runtime,
        DockControlService<Context> dock,BridgeExitService<Context> exit,MirrorSettingsService<Context> mirror,MirrorSideService<Canvas,Context> wing,
        SideCaptureService<Context> side,NavigationService<? extends Context> nav,LauncherHostService<ViewGroup> host,OverlayCaptureHandle pointer,
        Supplier<LegacyPollService<LegacyStatusRecord,LegacyTaskRecord,LegacySystemRecord,LegacyTelemetryRecord>> poll,
        Function<LegacyOverlayEffects,LegacyOverlayService<LegacyStatusRecord,LegacyTaskRecord,LegacySystemRecord,LegacyTelemetryRecord>> overlay,
        Function<BlackoutViewEffects,BlackoutService> blackout,BlackoutFactory window,Function<Context,LocalAudioService> audio,
        Function<Context,LocalMetricsService> metrics,Function<Context,PackagePresentationService<PackageManager,Drawable>> packages,
        Function<Context,MirrorPreferencesService> prefs){
        this.client=client;this.runtime=runtime;this.dock=dock;this.exit=exit;this.mirror=mirror;this.wing=wing;this.side=side;this.nav=nav;launcherHost=host;
        this.pointer=pointer;this.poll=poll;this.overlay=overlay;this.blackout=blackout;blackoutWindow=window;this.audio=audio;this.metrics=metrics;this.packages=packages;this.prefs=prefs;
    }
}
