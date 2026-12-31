package com.extbridge.daemon.repo;
import com.extbridge.daemon.model.TaskRect;
public interface SplitRuntimeRepository{
    long uptime();
    boolean protectedPackage(String pkg);
    boolean allowedCompat(String pkg);
    boolean allowedLaunch(String pkg,String cls);
    boolean allowedTask(int tid,String pkg,boolean blockDisplay0);
    int findTask(String pkg);
    int mode(String pkg);
    int taskWindowMode(int tid);
    TaskRect taskBounds(int tid);
    TaskRect splitBounds(int slot,float ratio);
    float clampRatio(float ratio);
    int width();int height();
    void compat(String pkg,int mode,boolean force);
    void fullscreen(int tid,boolean sync);
    void multiWindow(int tid,TaskRect bounds,boolean force);
    boolean bringFront(int tid,TaskRect bounds);
    void post(Runnable callback,long delay);
    void notifyHelper();
    boolean switchTask(int tid,String pkg);
}
