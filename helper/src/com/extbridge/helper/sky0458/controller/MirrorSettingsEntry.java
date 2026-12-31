package com.extbridge.helper.sky0458.controller;
import android.content.Context;
import com.extbridge.helper.sky0458.service.MirrorSettingsService;
import java.util.List;
public final class MirrorSettingsEntry{
    private static MirrorSettingsService<Context> service;
    private MirrorSettingsEntry(){}
    public static void install(MirrorSettingsService<Context> value){service=java.util.Objects.requireNonNull(value);}
    public static List<String> getMirrorPresetSlots(Context c){return service.getMirrorPresetSlots(c);}
    public static String getMirrorPresetSlotsRaw(Context c){return service.getMirrorPresetSlotsRaw(c);}
    public static void setMirrorPresetSlots(Context c,List<String> slots){service.setMirrorPresetSlots(c,slots);}
    public static String getMirrorMemoText(Context c){return service.getMirrorMemoText(c);}
    public static void setMirrorMemoText(Context c,String t){service.setMirrorMemoText(c,t);}
    public static int getMirrorWidgetId(Context c,int slot){return service.getMirrorWidgetId(c,slot);}
    public static void setMirrorWidgetId(Context c,int slot,int id){service.setMirrorWidgetId(c,slot,id);}
    public static String getMirrorThemeId(Context c){return service.getMirrorThemeId(c);}
    public static void setMirrorThemeId(Context c,String id){service.setMirrorThemeId(c,id);}
    public static int getMirrorCustomBg(Context c){return service.getMirrorCustomBg(c);}
    public static void setMirrorCustomBg(Context c,int color){service.setMirrorCustomBg(c,color);}
    public static int getMirrorCursorSpeedIdx(Context c){return service.getMirrorCursorSpeedIdx(c);}
    public static void setMirrorCursorSpeedIdx(Context c,int n){service.setMirrorCursorSpeedIdx(c,n);}
    public static int getMirrorWidgetRatio(Context c,int slot){return service.getMirrorWidgetRatio(c,slot);}
    public static void setMirrorWidgetRatio(Context c,int slot,int mode){service.setMirrorWidgetRatio(c,slot,mode);}
}
