package com.extbridge.helper.sky0458.repo.manager;
import com.extbridge.helper.sky0458.model.*;
import java.util.List;
import java.util.Map;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.IBinder;
import com.extbridge.helper.sky0458.repo.LegacyClientRepository;
/** Platform adapter delegates to the existing five verified v1 wire codecs. */
public final class AndroidLegacyClientRepository implements LegacyClientRepository<IBinder,Context,Bitmap,Rect> {
    public void setOnBinderReady(Runnable r){BinderConnectionRepository.setOnBinderReady(r);}
    public void removeOnBinderReady(Runnable r){BinderConnectionRepository.removeOnBinderReady(r);}
    public void setBinder(IBinder b){BinderConnectionRepository.setBinder(b);}
    public void requestBinder(Context ctx){BinderConnectionRepository.requestBinder(ctx);}
    public IBinder getService(){return BinderConnectionRepository.getService();}
    public <T extends LegacyStatusRecord> T readStatus(T value){return LegacyStatusRepository.read(value);}
    public int toggleInput(){return LegacyInputWireRepository.toggleInput();}
    public int setInputMode(int mode){return LegacyInputWireRepository.setInputMode(mode);}
    public void sendBack(){LegacyInputWireRepository.sendBack();}
    public void relaunchLauncher(){LegacyTaskWireRepository.relaunchLauncher();}
    public void sendHome(){LegacyInputWireRepository.sendHome();}
    public void rebuild(){LegacyDisplayWireRepository.rebuild();}
    public <T extends LegacyApplyRecord> T applyConfigDetailed(int w,int h,int dpi,float fps,int physModeId,int rot,T value){return LegacyDisplayWireRepository.applyConfigDetailed(w,h,dpi,fps,physModeId,rot,value);}
    public void shutdownDaemon(Context ctx){LegacySystemWireRepository.shutdownDaemon(ctx);}
    public int[] sendMouse(int actionType,float a1,float a2){return LegacyInputWireRepository.sendMouse(actionType,a1,a2);}
    public void sendKey(int keyCode,int metaState){LegacyInputWireRepository.sendKey(keyCode,metaState);}
    public void sendAscii(String txt){LegacyInputWireRepository.sendAscii(txt);}
    public void sendPaste(boolean useCtrlV){LegacyInputWireRepository.sendPaste(useCtrlV);}
    public boolean launchComponent(String pkg,String cls){return LegacyTaskWireRepository.launchComponent(pkg,cls);}
    public Bitmap getWallpaperBitmap(boolean force){return LegacyGraphicsWireRepository.getWallpaperBitmap(force);}
    public <T extends LegacyTaskRecord> List<T> getTasks(java.util.function.Supplier<T> factory){return LegacyTaskWireRepository.getTasks(factory);}
    public boolean switchToTask(int tid,String pkg){return LegacyTaskWireRepository.switchToTask(tid,pkg);}
    public boolean minimizeToExtHome(int tid,String pkg){return LegacyTaskWireRepository.minimizeToExtHome(tid,pkg);}
    public boolean removeTask(int tid){return LegacyTaskWireRepository.removeTask(tid);}
    public <T extends LegacySystemRecord> T getSysStatus(T value){return LegacySystemWireRepository.getSysStatus(value);}
    public boolean execSysAction(int act,int arg,String str){return LegacySystemWireRepository.execSysAction(act,arg,str);}
    public int setMirrorMode(int mode){return LegacyDisplayWireRepository.setMirrorMode(mode);}
    public int setFullscreenPolicy(int enable){return LegacyDisplayWireRepository.setFullscreenPolicy(enable);}
    public int setRotation(int rot){return LegacyDisplayWireRepository.setRotation(rot);}
    public int prepareAppLaunch(String pkg){return LegacyTaskWireRepository.prepareAppLaunch(pkg);}
    public Map<String,Integer> getAllAppModes(){return LegacyTaskWireRepository.getAllAppModes();}
    public boolean setAppMode(String pkg,int mode,boolean restart){return LegacyTaskWireRepository.setAppMode(pkg,mode,restart);}
    public boolean resetAllAppModes(){return LegacyTaskWireRepository.resetAllAppModes();}
    public <T extends LegacySplitRecord> T splitActionDetailed(int action,int arg,String pkg,String cls,T value){return LegacyTaskWireRepository.splitActionDetailed(action,arg,pkg,cls,value);}
    public <T extends LegacySnapshotRecord<Bitmap,Rect>> T captureTaskSnapshot(int tid,String pkg,boolean live,java.util.function.Supplier<T> factory){return LegacyGraphicsWireRepository.captureTaskSnapshot(tid,pkg,live,factory);}
    public int toggleTaskFreeform(int tid,String pkg,int enable){return LegacyTaskWireRepository.toggleTaskFreeform(tid,pkg,enable);}
    public int setMirrorSideMode(int mode){return LegacyDisplayWireRepository.setMirrorSideMode(mode);}
    public <T extends LegacyTelemetryRecord> T getMirrorTelemetry(T value){return LegacySystemWireRepository.getMirrorTelemetry(value);}
    public boolean ensureAppWidgetPermission(){return LegacySystemWireRepository.ensureAppWidgetPermission();}
    public void sendSideTouch(int action,float sx,float sy){LegacyInputWireRepository.sendSideTouch(action,sx,sy);}
    public int[] sendCapturedMirrorMouse(int action,float a1,float a2,float a3){return LegacyInputWireRepository.sendCapturedMirrorMouse(action,a1,a2,a3);}
    public int[] notifyMirrorEdgeHover(float px,float py){return LegacyInputWireRepository.notifyMirrorEdgeHover(px,py);}
}
