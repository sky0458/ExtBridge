package com.extbridge.daemon.repo;
import java.util.List;
import com.extbridge.daemon.model.*;
public interface ProjectionConfigRepository {
    /** An exact reported mode observation retained by the platform adapter for one request. */
    interface ReportedMode {
        int id();int width();int height();float fps();boolean request();
        default NativeModeFacts facts(){return new NativeModeFacts(width(),height(),fps());}
    }
    ProjectionConfigRecord load(ProjectionConfigRecord defaults);
    void save(ProjectionConfigRecord value);
    int fullscreenPolicy();int sideMode();void loadPolicy(int fullscreen,int side);
    List<ReportedMode> reportedModes();
    NativeModeFacts currentMode();
    int selectedId();int activeId();int mirrorMode();boolean schedulerAvailable();
    void sleep(long ms);void post(Runnable callback,long delay);
    void resizeOrRebuild();void requestMirrorRebuild();void transform();void reassert();void notifyHelper();
}
