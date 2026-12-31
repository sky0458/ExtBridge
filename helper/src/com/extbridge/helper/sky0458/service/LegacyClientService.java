package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.model.*;
import java.util.List;
import java.util.Map;
import com.extbridge.helper.sky0458.domain.LegacyClientDomain;
public final class LegacyClientService<B,C,I,R> {
    private final LegacyClientDomain<B,C,I,R> domain;
    public LegacyClientService(LegacyClientDomain<B,C,I,R> domain){this.domain=domain;}
    public void setOnBinderReady(Runnable r){domain.setOnBinderReady(r);}
    public void removeOnBinderReady(Runnable r){domain.removeOnBinderReady(r);}
    public void setBinder(B b){domain.setBinder(b);}
    public void requestBinder(C ctx){domain.requestBinder(ctx);}
    public B getService(){return domain.getService();}
    public <T extends LegacyStatusRecord> T readStatus(T value){return domain.readStatus(value);}
    public int toggleInput(){return domain.toggleInput();}
    public int setInputMode(int mode){return domain.setInputMode(mode);}
    public void sendBack(){domain.sendBack();}
    public void relaunchLauncher(){domain.relaunchLauncher();}
    public void sendHome(){domain.sendHome();}
    public void rebuild(){domain.rebuild();}
    public <T extends LegacyApplyRecord> T applyConfigDetailed(int w,int h,int dpi,float fps,int physModeId,int rot,T value){return domain.applyConfigDetailed(w,h,dpi,fps,physModeId,rot,value);}
    public void shutdownDaemon(C ctx){domain.shutdownDaemon(ctx);}
    public int[] sendMouse(int actionType,float a1,float a2){return domain.sendMouse(actionType,a1,a2);}
    public void sendKey(int keyCode,int metaState){domain.sendKey(keyCode,metaState);}
    public void sendAscii(String txt){domain.sendAscii(txt);}
    public void sendPaste(boolean useCtrlV){domain.sendPaste(useCtrlV);}
    public boolean launchComponent(String pkg,String cls){return domain.launchComponent(pkg,cls);}
    public I getWallpaperBitmap(boolean force){return domain.getWallpaperBitmap(force);}
    public <T extends LegacyTaskRecord> List<T> getTasks(java.util.function.Supplier<T> factory){return domain.getTasks(factory);}
    public boolean switchToTask(int tid,String pkg){return domain.switchToTask(tid,pkg);}
    public boolean minimizeToExtHome(int tid,String pkg){return domain.minimizeToExtHome(tid,pkg);}
    public boolean removeTask(int tid){return domain.removeTask(tid);}
    public <T extends LegacySystemRecord> T getSysStatus(T value){return domain.getSysStatus(value);}
    public boolean execSysAction(int act,int arg,String str){return domain.execSysAction(act,arg,str);}
    public int setMirrorMode(int mode){return domain.setMirrorMode(mode);}
    public int setFullscreenPolicy(int enable){return domain.setFullscreenPolicy(enable);}
    public int setRotation(int rot){return domain.setRotation(rot);}
    public int prepareAppLaunch(String pkg){return domain.prepareAppLaunch(pkg);}
    public Map<String,Integer> getAllAppModes(){return domain.getAllAppModes();}
    public boolean setAppMode(String pkg,int mode,boolean restart){return domain.setAppMode(pkg,mode,restart);}
    public boolean resetAllAppModes(){return domain.resetAllAppModes();}
    public <T extends LegacySplitRecord> T splitActionDetailed(int action,int arg,String pkg,String cls,T value){return domain.splitActionDetailed(action,arg,pkg,cls,value);}
    public <T extends LegacySnapshotRecord<I,R>> T captureTaskSnapshot(int tid,String pkg,boolean live,java.util.function.Supplier<T> factory){return domain.captureTaskSnapshot(tid,pkg,live,factory);}
    public int toggleTaskFreeform(int tid,String pkg,int enable){return domain.toggleTaskFreeform(tid,pkg,enable);}
    public int setMirrorSideMode(int mode){return domain.setMirrorSideMode(mode);}
    public <T extends LegacyTelemetryRecord> T getMirrorTelemetry(T value){return domain.getMirrorTelemetry(value);}
    public boolean ensureAppWidgetPermission(){return domain.ensureAppWidgetPermission();}
    public void sendSideTouch(int action,float sx,float sy){domain.sendSideTouch(action,sx,sy);}
    public int[] sendCapturedMirrorMouse(int action,float a1,float a2,float a3){return domain.sendCapturedMirrorMouse(action,a1,a2,a3);}
    public LegacySplitRecord splitActionDetailed(int action,int arg,String pkg,String cls){return splitActionDetailed(action,arg,pkg,cls,new LegacySplitRecord());}
    public LegacySnapshotRecord<I,R> captureTaskSnapshot(int tid,String pkg,boolean live){return captureTaskSnapshot(tid,pkg,live,LegacySnapshotRecord<I,R>::new);}
    public boolean splitAction(int action,int arg,String pkg,String cls){return splitActionDetailed(action,arg,pkg,cls).ok;}
    public boolean setSplitRatio(int v){return splitAction(4,Math.max(25,Math.min(75,v)),null,null);}
    public boolean swapSplitSlots(){return splitAction(5,0,null,null);}
    public boolean exitSplitMode(){return splitAction(6,0,null,null);}
    public int cycleRotation(){return setRotation(-1);}
    public int toggleFullscreenPolicy(){return setFullscreenPolicy(-1);}
    public int[] notifyMirrorEdgeHover(float px,float py){return domain.notifyMirrorEdgeHover(px,py);}
}
