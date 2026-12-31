package com.extbridge.daemon.repo;
import com.extbridge.daemon.model.PointerGeometry;
public interface PointerRuntimeRepository {
    boolean validExternal();boolean injectionAvailable();boolean schedulerAvailable();
    int mirrorMode();int mirrorSideMode();int desktopId();int sideId();int physicalW();int physicalH();int virtualW();int virtualH();
    PointerGeometry geometry();
    boolean insideMain(float x,float y);
    float[] map(boolean mirror,int target,float x,float y);
    long uptime();
    boolean helperTopDisplay0();boolean cursorVisible();
    void render(float x,float y,boolean pressing,boolean show);
    void touch(int action,long now,long downTime,float x,float y,int displayId);
    void mouse(int action,long now,long downTime,float x,float y,int buttons,int actionButton,float h,float v,int displayId)throws Exception;
    void post(Runnable callback,long delay);
    void sidePostChecks();void focus(int displayId);void reassertDisplay0();void back();void notifyCapture(boolean enter,float x,float y);
}
