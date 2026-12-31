package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.ShizukuAccessDomain;
import java.util.function.Consumer;
public final class ShizukuAccessService<C> {
    private final ShizukuAccessDomain<C> domain;
    public ShizukuAccessService(ShizukuAccessDomain<C> domain){this.domain=domain;}
    public void bindUiCallbacks(Runnable observer,Consumer<Boolean> permission){domain.bindUiCallbacks(observer,permission);}
    public void unbindUiCallbacks(){domain.unbindUiCallbacks();}
    public boolean installed(C context){return domain.installed(context);}
    public boolean binderAlive(){return domain.binderAlive();}
    public boolean preV11(){return domain.preV11();}
    public boolean permissionGranted(){return domain.permissionGranted();}
    public boolean readyAndGranted(){return domain.readyAndGranted();}
    public boolean showRationale(){return domain.showRationale();}
    public int remoteUid(){return domain.remoteUid();}
    public boolean requestPermissionIfPossible(){return domain.requestPermissionIfPossible();}
    public boolean openAppOrWebsite(C context){return domain.openAppOrWebsite(context);}
}
