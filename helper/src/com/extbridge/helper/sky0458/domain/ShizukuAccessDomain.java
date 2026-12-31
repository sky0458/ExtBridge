package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.repo.ShizukuAccessRepository;
import java.util.function.Consumer;
public final class ShizukuAccessDomain<C> {
    private final ShizukuAccessRepository<C> repo;
    public ShizukuAccessDomain(ShizukuAccessRepository<C> repo){this.repo=repo;}
    public void bindUiCallbacks(Runnable observer,Consumer<Boolean> permission){repo.bindUiCallbacks(observer,permission);}
    public void unbindUiCallbacks(){repo.unbindUiCallbacks();}
    public boolean installed(C context){return repo.installed(context);}
    public boolean binderAlive(){return repo.binderAlive();}
    public boolean preV11(){return repo.preV11();}
    public boolean permissionGranted(){return repo.permissionGranted();}
    public boolean readyAndGranted(){return repo.binderAlive()&&repo.permissionGranted();}
    public boolean showRationale(){return repo.showRationale();}
    public int remoteUid(){return repo.remoteUid();}
    public boolean requestPermissionIfPossible(){return repo.requestPermissionIfPossible();}
    public boolean openAppOrWebsite(C context){return repo.openAppOrWebsite(context);}
}
