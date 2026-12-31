package com.extbridge.helper.sky0458.repo;
import com.extbridge.helper.sky0458.model.LauncherApp;
import com.extbridge.helper.sky0458.model.LegacyStatusRecord;
import java.util.List;
import java.util.Map;
public interface LauncherRepository<C,I,B,H>{
    interface Backend<C,B,H>{
        LegacyStatusRecord status();
        boolean binderConnected();
        void requestBinder(C c);
        void onBinder(Runnable r);
        void removeBinder(Runnable r);
        void start(C c);
        void dockHidden(boolean hidden);
        void setHost(H host,int display);
        void clearHost(H host);
        void hostTouch(float x,float y);
        boolean accessibilityRunning();
        void assignSplit(int slot,int tid,String pkg,String cls);
        boolean launchComponent(String pkg,String cls);
        int prepareAppLaunch(String pkg);
        B wallpaper(boolean force);
        Map<String,Integer> modes();
        void setMode(String pkg,int mode,boolean restart);
        void resetModes();
    }
    Backend<C,B,H> backend();
    List<LauncherApp<I>> queryApps(C c);
    void launchSettings(C c,String pkg,String cls,Runnable notification);
    void worker(Runnable command);
    void launchExternal(C c,String pkg,String cls,int display,int mode,Runnable daemonFallback);
    void launchDefault(C c,String pkg,String cls);
}
