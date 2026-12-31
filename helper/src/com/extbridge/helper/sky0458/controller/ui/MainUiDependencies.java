package com.extbridge.helper.sky0458.controller.ui;
import android.app.Activity;
import android.appwidget.AppWidgetProviderInfo;
import android.appwidget.AppWidgetHost;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.IBinder;
import com.extbridge.helper.sky0458.service.*;
import java.util.function.Function;
/** Explicit UI composition inputs: existing feature services and a child Presentation chooser view. */
public final class MainUiDependencies{
    public final LegacyClientService<IBinder,Context,Bitmap,Rect> client;
    public final BridgeRuntimeService<Context> runtime;
    public final DockControlService<Context> dock;
    public final BridgeExitService<Context> exit;
    public final MirrorSettingsService<Context> mirror;
    public final ActivationFacadeService<Context> activation;
    public final ShizukuAccessService<Context> shizuku;
    public final OnboardingService<Context> onboarding;
    public final AppRulesService<Context,Drawable> rules;
    public final WidgetCatalogService<Context,AppWidgetProviderInfo,Drawable,AppWidgetHost> widgets;
    public final MonitorRecommendationService monitor;
    public final Function<Context,UiThemeService> theme;
    public final Function<Activity,OutputChooserHandle> output;
    public MainUiDependencies(LegacyClientService<IBinder,Context,Bitmap,Rect> client,BridgeRuntimeService<Context> runtime,
        DockControlService<Context> dock,BridgeExitService<Context> exit,MirrorSettingsService<Context> mirror,ActivationFacadeService<Context> activation,
        ShizukuAccessService<Context> shizuku,OnboardingService<Context> onboarding,AppRulesService<Context,Drawable> rules,
        WidgetCatalogService<Context,AppWidgetProviderInfo,Drawable,AppWidgetHost> widgets,MonitorRecommendationService monitor,
        Function<Context,UiThemeService> theme,Function<Activity,OutputChooserHandle> output){
        this.client=client;this.runtime=runtime;this.dock=dock;this.exit=exit;this.mirror=mirror;this.activation=activation;this.shizuku=shizuku;
        this.onboarding=onboarding;this.rules=rules;this.widgets=widgets;this.monitor=monitor;this.theme=theme;this.output=output;
    }
}
