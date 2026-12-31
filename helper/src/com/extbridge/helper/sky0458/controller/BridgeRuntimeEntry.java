package com.extbridge.helper.sky0458.controller;
import android.content.Context;
import com.extbridge.helper.sky0458.model.BridgeRuntimeHooks;
import com.extbridge.helper.sky0458.service.BridgeRuntimeService;
/** Framework lifecycle publication; all start/refresh/edge decisions use the service. */
public final class BridgeRuntimeEntry{
    private static BridgeRuntimeService<Context> service;
    private BridgeRuntimeEntry(){}
    public static void install(BridgeRuntimeService<Context> value){service=java.util.Objects.requireNonNull(value);}
    public static boolean stopping(){return service.stopping();}
    public static void setStopping(boolean v){service.setStopping(v);}
    public static void publish(BridgeRuntimeHooks hooks){service.publish(hooks);}
    public static void publish(Context context,BridgeRuntimeHooks hooks){service.publish(context,hooks);}
    public static void ensureStarted(Context ctx){service.ensureStarted(ctx);}
    public static void refresh(Context ctx){service.refresh(ctx);}
    public static void moveCursor(float x,float y,boolean pressing){service.moveCursor(x,y,pressing);}
    public static boolean blackoutActive(){return service.blackoutActive();}
    public static void toggleBlackout(Context ctx){service.toggleBlackout(ctx);}
    public static void dockHidden(boolean v){service.dockHidden(v);}
    public static void hostTouch(float x,float y){service.hostTouch(x,y);}
    public static void assignSplit(int slot,int tid,String pkg,String cls){service.assignSplit(slot,tid,pkg,cls);}
    public static void edgeCapture(boolean enter){service.edgeCapture(enter);}
}
