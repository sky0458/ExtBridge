package com.extbridge.helper.sky0458.controller;
import android.content.Context;
import android.graphics.Canvas;
import com.extbridge.helper.sky0458.model.MirrorWingSource;
import com.extbridge.helper.sky0458.service.MirrorSideService;
/** Composition entry for the real live view source, not a duplicate shadow renderer. */
public final class MirrorWingEntry{
    private static MirrorSideService<Canvas,Context> service;
    private MirrorWingEntry(){}
    public static void install(MirrorSideService<Canvas,Context> value){service=java.util.Objects.requireNonNull(value);}
    public static void publish(MirrorWingSource<Canvas> source){service.publish(source);}
    public static int[] meta(int slot){return service.meta(slot);}
    public static boolean render(Canvas canvas,int w,int h,int slot){return service.render(canvas,w,h,slot);}
}
