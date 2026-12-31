package com.extbridge.helper.sky0458.controller;

import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.IBinder;
import android.content.Context;
import com.extbridge.helper.sky0458.service.LegacyClientService;

import java.util.List;
import java.util.Map;

public final class BridgeClient {
    private BridgeClient(){}
    private static volatile LegacyClientService<IBinder,Context,Bitmap,Rect> client;
    public static void install(LegacyClientService<IBinder,Context,Bitmap,Rect> value){client=java.util.Objects.requireNonNull(value);}
    private static LegacyClientService<IBinder,Context,Bitmap,Rect> service(){
        LegacyClientService<IBinder,Context,Bitmap,Rect> current=client;
        if(current==null)throw new IllegalStateException("Helper composition not initialized");
        return current;
    }

    public static final String BINDER_DESC = "com.extbridge.daemon.IBridgeControl";
    public static final int SYS_WIFI = 1;
    public static final int SYS_BT = 2;
    public static final int SYS_AIRPLANE = 3;
    public static final int SYS_POWER_SAVE = 4;
    public static final int SYS_OPEN_SETTINGS = 5;
    public static final int SYS_SCREEN_DIM = 6;

    public static class TaskEntry extends com.extbridge.helper.sky0458.model.LegacyTaskRecord {}

    public static class SysStatus extends com.extbridge.helper.sky0458.model.LegacySystemRecord {}

    public static class Status extends com.extbridge.helper.sky0458.model.LegacyStatusRecord {}

    public static class MirrorTelemetry extends com.extbridge.helper.sky0458.model.LegacyTelemetryRecord {}

    public static void setOnBinderReady(Runnable r){service().setOnBinderReady(r);}
    public static void removeOnBinderReady(Runnable r){service().removeOnBinderReady(r);}
    public static void setBinder(IBinder b){service().setBinder(b);}
    public static void requestBinder(android.content.Context ctx){service().requestBinder(ctx);}
    public static IBinder getService(){return service().getService();}

    public static Status getStatus(){
        return service().readStatus(new Status());
    }

    public static int toggleInput(){return service().toggleInput();}

    public static int setInputMode(int mode){return service().setInputMode(mode);}

    public static void sendBack(){service().sendBack();}
    public static void relaunchLauncher(){service().relaunchLauncher();}
    public static void sendHome(){service().sendHome();}
    public static void rebuild(){service().rebuild();}

    public static boolean applyConfig(int w, int h, int dpi, float fps, int physModeId) {
        return applyConfig(w, h, dpi, fps, physModeId, -1);
    }

    public static class ApplyResult extends com.extbridge.helper.sky0458.model.LegacyApplyRecord {}

    public static boolean applyConfig(int w, int h, int dpi, float fps, int physModeId, int rot) {
        return applyConfigDetailed(w, h, dpi, fps, physModeId, rot).ok;
    }

    public static ApplyResult applyConfigDetailed(int w, int h, int dpi, float fps, int physModeId, int rot){return service().applyConfigDetailed(w, h, dpi, fps, physModeId, rot, new ApplyResult());}

    public static void shutdownDaemon(android.content.Context ctx){service().shutdownDaemon(ctx);}

    public static int[] sendMouse(int actionType, float a1, float a2){return service().sendMouse(actionType, a1, a2);}

    public static void sendKey(int keyCode, int metaState){service().sendKey(keyCode, metaState);}

    public static void sendAscii(String txt){service().sendAscii(txt);}

    public static void sendPaste(boolean useCtrlV){service().sendPaste(useCtrlV);}

    public static boolean launchComponent(String pkg, String cls){return service().launchComponent(pkg, cls);}

    public static Bitmap getWallpaperBitmap(boolean force){return service().getWallpaperBitmap(force);}

    public static List<TaskEntry> getTasks(){return service().getTasks(TaskEntry::new);}

    public static boolean switchToTask(int taskId, String pkg){return service().switchToTask(taskId, pkg);}

    public static boolean minimizeToExtHome(int taskId, String pkg){return service().minimizeToExtHome(taskId, pkg);}

    public static boolean removeTask(int taskId){return service().removeTask(taskId);}

    public static SysStatus getSysStatus(){return service().getSysStatus(new SysStatus());}

    public static boolean execSysAction(int act, int arg, String str){return service().execSysAction(act, arg, str);}

    public static final int MIRROR_MODE_DEX = 0;
    public static final int MIRROR_MODE_MIRROR = 1;


    public static int setMirrorMode(int mode){return service().setMirrorMode(mode);}

    public static int toggleMirrorMode() {
        return setMirrorMode(-1);
    }

    public static int setFullscreenPolicy(int enable){return service().setFullscreenPolicy(enable);}

    public static int toggleFullscreenPolicy() {
        return setFullscreenPolicy(-1);
    }

    public static int setRotation(int rot){return service().setRotation(rot);}

    public static int cycleRotation() {
        return setRotation(-1);
    }


    public static final int APP_MODE_DEFAULT = 0;
    public static final int APP_MODE_LAND_FULL = 1;
    public static final int APP_MODE_PORT_COMPAT = 2;
    public static final int APP_MODE_FREEFORM = 3;





    public static int prepareAppLaunch(String pkg){return service().prepareAppLaunch(pkg);}

    public static Map<String, Integer> getAllAppModes(){return service().getAllAppModes();}

    public static boolean setAppMode(String pkg, int mode, boolean restart){return service().setAppMode(pkg, mode, restart);}

    public static boolean resetAllAppModes(){return service().resetAllAppModes();}

    public static final int SPLIT_ASSIGN_LEFT_TOP = 1;
    public static final int SPLIT_ASSIGN_RIGHT_BOTTOM = 2;
    public static final int SPLIT_TOGGLE_QUICK = 3;
    public static final int SPLIT_SET_RATIO = 4;
    public static final int SPLIT_SWAP = 5;
    public static final int SPLIT_EXIT = 6;

    public static final class SplitResult extends com.extbridge.helper.sky0458.model.LegacySplitRecord {}

    public static SplitResult splitActionDetailed(int action, int arg, String pkg, String cls){return service().splitActionDetailed(action, arg, pkg, cls, new SplitResult());}

    public static boolean splitAction(int action, int arg, String pkg, String cls) {
        return splitActionDetailed(action, arg, pkg, cls).ok;
    }

    public static final class TaskSnapshotData extends com.extbridge.helper.sky0458.model.LegacySnapshotRecord<Bitmap, Rect> {}

    public static TaskSnapshotData captureTaskSnapshot(int taskId, String pkg, boolean live){return service().captureTaskSnapshot(taskId, pkg, live, TaskSnapshotData::new);}

    public static boolean assignSplitSlot(int slot, String pkg, String cls) {
        return splitAction(slot == 0 ? SPLIT_ASSIGN_LEFT_TOP : SPLIT_ASSIGN_RIGHT_BOTTOM, -1, pkg, cls);
    }

    public static boolean toggleQuickSplit() {
        return splitAction(SPLIT_TOGGLE_QUICK, 0, null, null);
    }

    public static boolean setSplitRatio(int ratioPct) {
        return splitAction(SPLIT_SET_RATIO, Math.max(25, Math.min(75, ratioPct)), null, null);
    }

    public static boolean swapSplitSlots() {
        return splitAction(SPLIT_SWAP, 0, null, null);
    }

    public static boolean exitSplitMode() {
        return splitAction(SPLIT_EXIT, 0, null, null);
    }

    /** Switches a task between floating freeform window (1) and fullscreen (0); -1 toggles. */
    public static int toggleTaskFreeform(int taskId, String pkg, int enableFreeform){return service().toggleTaskFreeform(taskId, pkg, enableFreeform);}

    public static final int MIRROR_SIDE_OFF = 0;
    public static final int MIRROR_SIDE_ALIGN_LEFT = 1;
    public static final int MIRROR_SIDE_ALIGN_RIGHT = 2;
    public static final int MIRROR_SIDE_CENTER_DUAL = 3;

    public static int setMirrorSideMode(int mode){return service().setMirrorSideMode(mode);}

    public static MirrorTelemetry getMirrorTelemetry(){return service().getMirrorTelemetry(new MirrorTelemetry());}

    public static boolean ensureAppWidgetPermission(){return service().ensureAppWidgetPermission();}

    public static void sendSideTouch(int actionMasked, float sx, float sy){service().sendSideTouch(actionMasked, sx, sy);}

    public static int[] sendCapturedMirrorMouse(int actionType, float a1, float a2, float a3){return service().sendCapturedMirrorMouse(actionType, a1, a2, a3);}

    public static int[] notifyMirrorEdgeHover(float px, float py){return service().notifyMirrorEdgeHover(px, py);}

}
