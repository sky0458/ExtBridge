package com.extbridge.daemon.repo;
import com.extbridge.daemon.model.SplitDesktopState;
public interface TaskActionRuntimeRepository{
    int desktopId();int sideId();int externalId();int mirrorMode();int inputMode();
    boolean suspended();boolean schedulerAvailable();boolean fullscreenPolicy();long uptime();
    boolean allowedLaunch(String pkg,String cls);boolean allowedTask(int tid,String pkg,boolean blockDisplay0);
    int findTask(String pkg);int launcherTask();int mode(String pkg);int windowMode(int tid);
    void applyCompat(String pkg,int mode,boolean force);void clearDeprecatedFreeform(String pkg);
    boolean splitActive();SplitDesktopState splitState();long lastSplitAction();
    int routeLaunch(String pkg,String cls,boolean launcher);boolean routeSwitch(int tid,String pkg);
    void exitSplit(boolean focus);void detachSplit(String pkg,int tid);
    void fullscreen(int tid,boolean sync);boolean removeRaw(int id);
    void postLease(Runnable r,long delay);void postFocus(Runnable r,long delay);void focus(int id);void reassertDisplay0();
    void notifyHelper();String shell(String... args);
}
