package com.extbridge.helper.sky0458.controller;
import android.content.Context;
import com.extbridge.helper.sky0458.service.BridgeExitService;
public final class BridgeExitEntry{
    private static BridgeExitService<Context> service;
    private BridgeExitEntry(){}
    public static void install(BridgeExitService<Context> value){service=java.util.Objects.requireNonNull(value);}
    public static void exit(Context ctx){service.exit(ctx);}
}
