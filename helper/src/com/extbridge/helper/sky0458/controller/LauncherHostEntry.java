package com.extbridge.helper.sky0458.controller;
import android.view.ViewGroup;
import com.extbridge.helper.sky0458.service.LauncherHostService;
public final class LauncherHostEntry{
    private static LauncherHostService<ViewGroup> service;
    private LauncherHostEntry(){}
    public static void install(LauncherHostService<ViewGroup> value){service=java.util.Objects.requireNonNull(value);}
    public static ViewGroup host(){return service.state().host;}
    public static int displayId(){return service.state().displayId;}
    public static void set(ViewGroup host,int id){service.set(host,id);}
    public static void clear(ViewGroup host){service.clear(host);}
}
