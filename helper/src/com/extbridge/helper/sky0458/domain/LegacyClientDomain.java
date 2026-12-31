package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.*;
import java.util.List;
import java.util.Map;
import com.extbridge.helper.sky0458.repo.LegacyClientRepository;
public final class LegacyClientDomain<B,C,I,R> {
    private final LegacyClientRepository<B,C,I,R> repo;
    public LegacyClientDomain(LegacyClientRepository<B,C,I,R> repo){this.repo=repo;}
    public void setOnBinderReady(Runnable r){repo.setOnBinderReady(r);}
    public void removeOnBinderReady(Runnable r){repo.removeOnBinderReady(r);}
    public void setBinder(B b){repo.setBinder(b);}
    public void requestBinder(C ctx){repo.requestBinder(ctx);}
    public B getService(){return repo.getService();}
    public <T extends LegacyStatusRecord> T readStatus(T value){return repo.readStatus(value);}
    public int toggleInput(){return repo.toggleInput();}
    public int setInputMode(int mode){return repo.setInputMode(mode);}
    public void sendBack(){repo.sendBack();}
    public void relaunchLauncher(){repo.relaunchLauncher();}
    public void sendHome(){repo.sendHome();}
    public void rebuild(){repo.rebuild();}
    public <T extends LegacyApplyRecord> T applyConfigDetailed(int w,int h,int dpi,float fps,int physModeId,int rot,T value){return repo.applyConfigDetailed(w,h,dpi,fps,physModeId,rot,value);}
    public void shutdownDaemon(C ctx){repo.shutdownDaemon(ctx);}
    public int[] sendMouse(int actionType,float a1,float a2){return repo.sendMouse(actionType,a1,a2);}
    public void sendKey(int keyCode,int metaState){repo.sendKey(keyCode,metaState);}
    public void sendAscii(String txt){repo.sendAscii(txt);}
    public void sendPaste(boolean useCtrlV){repo.sendPaste(useCtrlV);}
    public boolean launchComponent(String pkg,String cls){return repo.launchComponent(pkg,cls);}
    public I getWallpaperBitmap(boolean force){return repo.getWallpaperBitmap(force);}
    public <T extends LegacyTaskRecord> List<T> getTasks(java.util.function.Supplier<T> factory){return repo.getTasks(factory);}
    public boolean switchToTask(int tid,String pkg){return repo.switchToTask(tid,pkg);}
    public boolean minimizeToExtHome(int tid,String pkg){return repo.minimizeToExtHome(tid,pkg);}
    public boolean removeTask(int tid){return repo.removeTask(tid);}
    public <T extends LegacySystemRecord> T getSysStatus(T value){return repo.getSysStatus(value);}
    public boolean execSysAction(int act,int arg,String str){return repo.execSysAction(act,arg,str);}
    public int setMirrorMode(int mode){return repo.setMirrorMode(mode);}
    public int setFullscreenPolicy(int enable){return repo.setFullscreenPolicy(enable);}
    public int setRotation(int rot){return repo.setRotation(rot);}
    public int prepareAppLaunch(String pkg){return repo.prepareAppLaunch(pkg);}
    public Map<String,Integer> getAllAppModes(){return repo.getAllAppModes();}
    public boolean setAppMode(String pkg,int mode,boolean restart){return repo.setAppMode(pkg,mode,restart);}
    public boolean resetAllAppModes(){return repo.resetAllAppModes();}
    public <T extends LegacySplitRecord> T splitActionDetailed(int action,int arg,String pkg,String cls,T value){return repo.splitActionDetailed(action,arg,pkg,cls,value);}
    public <T extends LegacySnapshotRecord<I,R>> T captureTaskSnapshot(int tid,String pkg,boolean live,java.util.function.Supplier<T> factory){return repo.captureTaskSnapshot(tid,pkg,live,factory);}
    public int toggleTaskFreeform(int tid,String pkg,int enable){return repo.toggleTaskFreeform(tid,pkg,enable);}
    public int setMirrorSideMode(int mode){return repo.setMirrorSideMode(mode);}
    public <T extends LegacyTelemetryRecord> T getMirrorTelemetry(T value){return repo.getMirrorTelemetry(value);}
    public boolean ensureAppWidgetPermission(){return repo.ensureAppWidgetPermission();}
    public void sendSideTouch(int action,float sx,float sy){repo.sendSideTouch(action,sx,sy);}
    public int[] sendCapturedMirrorMouse(int action,float a1,float a2,float a3){return repo.sendCapturedMirrorMouse(action,a1,a2,a3);}
    public int[] notifyMirrorEdgeHover(float px,float py){return repo.notifyMirrorEdgeHover(px,py);}
}
