package com.extbridge.helper.sky0458.controller;
import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import com.extbridge.helper.sky0458.service.NavigationService;
/** Android accessibility lifecycle and framework-only action bridge. */
public class NavAssistEntry extends AccessibilityService{
    private static NavigationService<NavAssistEntry> service;
    public static void install(NavigationService<NavAssistEntry> value){service=java.util.Objects.requireNonNull(value);}
    public static boolean isRunning(){return service.running();}
    public static NavAssistEntry getInstance(){return service.context();}
    public static void setOnStateChanged(Runnable r){service.observe(r);}
    public static void performBack(){service.action(GLOBAL_ACTION_BACK);}
    public static void performHome(){service.action(GLOBAL_ACTION_HOME);}
    public static void performRecents(){service.action(GLOBAL_ACTION_RECENTS);}
    @Override protected void onServiceConnected(){
        super.onServiceConnected();
        service.connect(this,this::performGlobalAction);
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event){}
    @Override public void onInterrupt(){}
    @Override public boolean onUnbind(android.content.Intent intent){
        service.disconnect();
        return super.onUnbind(intent);
    }
}
