package com.extbridge.helper.sky0458.repo;
import java.util.function.Consumer;
public interface ShizukuAccessRepository<C> {
    void bindUiCallbacks(Runnable observer,Consumer<Boolean> permission);
    void unbindUiCallbacks();
    boolean installed(C context);
    boolean binderAlive();
    boolean preV11();
    boolean permissionGranted();
    boolean showRationale();
    int remoteUid();
    boolean requestPermissionIfPossible();
    boolean openAppOrWebsite(C context);
}
