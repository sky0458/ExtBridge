package com.extbridge.helper.sky0458.controller;
import android.content.Context;
import com.extbridge.helper.sky0458.service.DockControlService;
public final class DockControlEntry{
    private static DockControlService<Context> service;
    private DockControlEntry(){}
    public static void install(DockControlService<Context> value){service=java.util.Objects.requireNonNull(value);}
    public static boolean enabled(Context ctx){return service.enabled(ctx);}
    public static void set(Context ctx,boolean v){service.set(ctx,v);}
}
