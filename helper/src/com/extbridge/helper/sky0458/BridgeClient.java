package com.extbridge.helper.sky0458;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ColorSpace;
import android.graphics.Rect;
import android.hardware.HardwareBuffer;
import android.os.IBinder;
import android.os.Parcel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BridgeClient {
    public static final String BINDER_DESC = "com.extbridge.daemon.IBridgeControl";
    public static final int SYS_WIFI = 1;
    public static final int SYS_BT = 2;
    public static final int SYS_AIRPLANE = 3;
    public static final int SYS_POWER_SAVE = 4;
    public static final int SYS_OPEN_SETTINGS = 5;
    public static final int SYS_SCREEN_DIM = 6;

    public static class TaskEntry {
        public int taskId;
        public String pkg;
        public int flags;
        public boolean onExt() { return (flags & 1) != 0; }
        public boolean isRunning() { return (flags & 2) != 0; }
        public boolean isTopExt() { return (flags & 4) != 0; }
        public boolean isFreeform() { return (flags & 8) != 0; }
        public boolean isInSplit() { return (flags & 16) != 0; }
    }

    public static class SysStatus {
        public boolean valid;
        public boolean wifiOn;
        public String wifiSsid = "";
        public boolean btOn;
        public String btName = "";
        public boolean airplaneOn;
        public boolean powerSaveOn;
        public boolean screenDimmed;
    }

    private static volatile Bitmap sCachedWpBitmap;
    public static class Status extends com.extbridge.helper.sky0458.model.LegacyStatusRecord {}

    public static class MirrorTelemetry {
        public boolean valid;
        public String audioRoute = "平板外放";
        public String audioDetail = "";
        public String mediaPkg = "";
        public int mediaState = 0; // 0=none, 1=stopped, 2=paused, 3=playing
        public String mediaTitle = "";
        public String mediaSubtitle = "";
        public String calendarText = "";
        public String battDetail = "";
        public String wifiDetail = "";
    }

    public static void setOnBinderReady(Runnable r){com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.setOnBinderReady(r);}
    public static void removeOnBinderReady(Runnable r){com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.removeOnBinderReady(r);}
    public static void setBinder(IBinder b){com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.setBinder(b);}
    public static void requestBinder(android.content.Context ctx){com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.requestBinder(ctx);}
    public static IBinder getService(){return com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.getService();}
    private static void sendCtlSocketCmdAsync(String cmd){com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.sendCtlSocketCmdAsync(cmd);}
    private static Parcel obtainInterfaceParcel(){return com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.obtainInterfaceParcel();}

    public static Status getStatus(){
        return com.extbridge.helper.sky0458.repo.manager.LegacyStatusRepository.read(new Status());
    }

    public static int toggleInput() {
        return simpleCall(10);
    }

    public static int setInputMode(int mode) {
        IBinder b = getService();
        if (b == null) return -1;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(mode);
            b.transact(19, d, r, 0);
            return r.readInt();
        } catch (Throwable t) {
            return -1;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static void sendBack() { simpleOneWay(11); }
    public static void relaunchLauncher() { simpleOneWay(12); }
    public static void sendHome() { simpleOneWay(13); }
    public static void rebuild() { simpleOneWay(21); }

    public static boolean applyConfig(int w, int h, int dpi, float fps, int physModeId) {
        return applyConfig(w, h, dpi, fps, physModeId, -1);
    }

    public static class ApplyResult {
        public boolean ok;
        public int physResult; // 0=ok/unchanged, 1=switched, -1=edid unsupported, -2=invoke failed, -3=system locked physical mode
        public int physW;
        public int physH;
        public float physFps;
    }

    public static boolean applyConfig(int w, int h, int dpi, float fps, int physModeId, int rot) {
        return applyConfigDetailed(w, h, dpi, fps, physModeId, rot).ok;
    }

    public static ApplyResult applyConfigDetailed(int w, int h, int dpi, float fps, int physModeId, int rot) {
        ApplyResult res = new ApplyResult();
        IBinder b = getService();
        if (b == null) return res;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(w);
            d.writeInt(h);
            d.writeInt(dpi);
            d.writeInt(Math.round(fps * 100f));
            d.writeInt(physModeId);
            d.writeInt(rot);
            b.transact(16, d, r, 0);
            res.ok = r.readInt() == 1;
            if (r.dataAvail() >= 16) {
                res.physResult = r.readInt();
                res.physW = r.readInt();
                res.physH = r.readInt();
                res.physFps = r.readInt() / 100f;
            }
            return res;
        } catch (Throwable t) {
            return res;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static void shutdownDaemon(android.content.Context ctx) {
        sendCtlSocketCmdAsync("SHUTDOWN");
        IBinder b = getService();
        if (b != null) {
            Parcel d = obtainInterfaceParcel();
            Parcel r = Parcel.obtain();
            try {
                b.transact(99, d, r, 0);
            } catch (Throwable ignored) {
            } finally {
                d.recycle();
                r.recycle();
            }
        }
        com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.clear(b);
    }

    public static int[] sendMouse(int actionType, float a1, float a2) {
        IBinder b = getService();
        if (b == null) return null;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(actionType);
            d.writeFloat(a1);
            d.writeFloat(a2);
            if (!b.transact(17, d, r, 0) || r.dataAvail() < 8) return null;
            int cx = r.readInt();
            int cy = r.readInt();
            int inj = r.dataAvail() >= 4 ? r.readInt() : 1;
            return new int[]{cx, cy, inj};
        } catch (Throwable t) {
            return null;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static void sendKey(int keyCode, int metaState) {
        IBinder b = getService();
        if (b == null) return;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(0);
            d.writeInt(keyCode);
            d.writeInt(metaState);
            d.writeString(null);
            b.transact(18, d, r, 0);
        } catch (Throwable ignored) {
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static void sendAscii(String txt) {
        IBinder b = getService();
        if (b == null) return;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(1);
            d.writeInt(0);
            d.writeInt(0);
            d.writeString(txt);
            b.transact(18, d, r, 0);
        } catch (Throwable ignored) {
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static void sendPaste(boolean useCtrlV) {
        IBinder b = getService();
        if (b == null) return;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(2);
            d.writeInt(useCtrlV ? 1 : 0);
            d.writeInt(0);
            d.writeString(null);
            b.transact(18, d, r, 0);
        } catch (Throwable ignored) {
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static boolean launchComponent(String pkg, String cls) {
        IBinder b = getService();
        if (b == null) return false;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeString(pkg);
            d.writeString(cls);
            return b.transact(20, d, r, 0) && r.dataAvail() >= 4 && r.readInt() == 1;
        } catch (Throwable ignored) {
            return false;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static Bitmap getWallpaperBitmap(boolean force) {
        if (!force && sCachedWpBitmap != null && !sCachedWpBitmap.isRecycled()) {
            return sCachedWpBitmap;
        }
        IBinder b = getService();
        if (b == null) return sCachedWpBitmap;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(force ? 1 : 0);
            if (b.transact(22, d, r, 0)) {
                byte[] bytes = r.createByteArray();
                if (bytes != null && bytes.length > 0) {
                    Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                    if (bmp != null) {
                        sCachedWpBitmap = bmp;
                        return bmp;
                    }
                }
            }
        } catch (Throwable ignored) {
        } finally {
            d.recycle();
            r.recycle();
        }
        return sCachedWpBitmap;
    }

    public static List<TaskEntry> getTasks() {
        List<TaskEntry> out = new ArrayList<>();
        IBinder b = getService();
        if (b == null) return out;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            if (b.transact(23, d, r, 0)) {
                int n = r.readInt();
                for (int i = 0; i < n && i < 20; i++) {
                    TaskEntry te = new TaskEntry();
                    te.taskId = r.readInt();
                    te.pkg = r.readString();
                    te.flags = r.readInt();
                    if (te.pkg != null && !te.pkg.isEmpty()) out.add(te);
                }
            }
        } catch (Throwable ignored) {
        } finally {
            d.recycle();
            r.recycle();
        }
        return out;
    }

    public static boolean switchToTask(int taskId, String pkg) {
        IBinder b = getService();
        if (b == null) return false;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(taskId);
            d.writeString(pkg);
            b.transact(24, d, r, 0);
            return r.readInt() == 1;
        } catch (Throwable ignored) {
            return false;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static boolean minimizeToExtHome(int taskId, String pkg) {
        IBinder b = getService();
        if (b == null) return false;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(taskId);
            d.writeString(pkg);
            b.transact(37, d, r, 0);
            return r.readInt() == 1;
        } catch (Throwable ignored) {
            return false;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static boolean removeTask(int taskId) {
        IBinder b = getService();
        if (b == null) return false;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(taskId);
            b.transact(25, d, r, 0);
            return r.readInt() == 1;
        } catch (Throwable ignored) {
            return false;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static SysStatus getSysStatus() {
        SysStatus st = new SysStatus();
        IBinder b = getService();
        if (b == null) return st;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            if (b.transact(26, d, r, 0)) {
                st.valid = true;
                st.wifiOn = r.readInt() == 1;
                String ws = r.readString();
                st.wifiSsid = ws != null ? ws : "";
                st.btOn = r.readInt() == 1;
                String bn = r.readString();
                st.btName = bn != null ? bn : "";
                st.airplaneOn = r.readInt() == 1;
                st.powerSaveOn = r.readInt() == 1;
                st.screenDimmed = (r.dataAvail() >= 4) && (r.readInt() == 1);
            }
        } catch (Throwable ignored) {
        } finally {
            d.recycle();
            r.recycle();
        }
        return st;
    }

    public static boolean execSysAction(int act, int arg, String str) {
        IBinder b = getService();
        if (b == null) return false;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(act);
            d.writeInt(arg);
            d.writeString(str);
            b.transact(27, d, r, 0);
            return r.readInt() == 1;
        } catch (Throwable ignored) {
            return false;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static final int MIRROR_MODE_DEX = 0;
    public static final int MIRROR_MODE_MIRROR = 1;

    public static String mirrorModeLabel(int mode) {
        return mode == MIRROR_MODE_MIRROR ? "原生镜像" : "DeX 扩展桌面";
    }

    public static int setMirrorMode(int mode) {
        IBinder b = getService();
        if (b == null) return -1;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(mode);
            b.transact(28, d, r, 0);
            return r.readInt();
        } catch (Throwable ignored) {
            return -1;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static int toggleMirrorMode() {
        return setMirrorMode(-1);
    }

    public static int setFullscreenPolicy(int enable) {
        IBinder b = getService();
        if (b == null) return -1;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(enable);
            b.transact(29, d, r, 0);
            return r.readInt();
        } catch (Throwable ignored) {
            return -1;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static int toggleFullscreenPolicy() {
        return setFullscreenPolicy(-1);
    }

    public static int setRotation(int rot) {
        IBinder b = getService();
        if (b == null) return -1;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(rot);
            b.transact(34, d, r, 0);
            return r.readInt();
        } catch (Throwable ignored) {
            return -1;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static int cycleRotation() {
        return setRotation(-1);
    }

    public static String rotationLabel(int rot) {
        int r = ((rot % 4) + 4) % 4;
        switch (r) {
            case 1: return "90° 竖屏";
            case 2: return "180° 倒置";
            case 3: return "270° 竖屏";
            default: return "0° 横屏";
        }
    }

    public static final int APP_MODE_DEFAULT = 0;
    public static final int APP_MODE_LAND_FULL = 1;
    public static final int APP_MODE_PORT_COMPAT = 2;
    public static final int APP_MODE_FREEFORM = 3;

    public static String appModeLabel(int mode) {
        switch (mode) {
            case APP_MODE_LAND_FULL: return "强制横屏全屏";
            case APP_MODE_PORT_COMPAT: return "竖屏居中兼容";
            default: return "跟随系统默认";
        }
    }

    public static String appModeBadge(int mode) {
        switch (mode) {
            case APP_MODE_LAND_FULL: return "横屏全屏";
            case APP_MODE_PORT_COMPAT: return "竖屏兼容";
            default: return "";
        }
    }

    public static int prepareAppLaunch(String pkg) {
        if (pkg == null || pkg.isEmpty()) return 0;
        IBinder b = getService();
        if (b == null) return 0;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeString(pkg);
            b.transact(30, d, r, 0);
            return r.readInt();
        } catch (Throwable ignored) {
            return 0;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static Map<String, Integer> getAllAppModes() {
        Map<String, Integer> map = new HashMap<>();
        IBinder b = getService();
        if (b == null) return map;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            b.transact(31, d, r, 0);
            String s = r.readString();
            if (s != null && !s.isEmpty()) {
                for (String item : s.split(";")) {
                    int eq = item.indexOf('=');
                    if (eq > 0 && eq < item.length() - 1) {
                        String pkg = item.substring(0, eq).trim();
                        int mode = Integer.parseInt(item.substring(eq + 1).trim());
                        if (!pkg.isEmpty() && mode >= 0 && mode <= 3) {
                            map.put(pkg, mode);
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        } finally {
            d.recycle();
            r.recycle();
        }
        return map;
    }

    public static boolean setAppMode(String pkg, int mode, boolean restart) {
        if (pkg == null || pkg.isEmpty()) return false;
        IBinder b = getService();
        if (b == null) return false;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeString(pkg);
            d.writeInt(mode);
            d.writeInt(restart ? 1 : 0);
            b.transact(32, d, r, 0);
            return r.readInt() == 1;
        } catch (Throwable ignored) {
            return false;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static boolean resetAllAppModes() {
        return simpleCall(33) == 1;
    }

    public static final int SPLIT_ASSIGN_LEFT_TOP = 1;
    public static final int SPLIT_ASSIGN_RIGHT_BOTTOM = 2;
    public static final int SPLIT_TOGGLE_QUICK = 3;
    public static final int SPLIT_SET_RATIO = 4;
    public static final int SPLIT_SWAP = 5;
    public static final int SPLIT_EXIT = 6;

    public static final class SplitResult {
        public boolean ok;
        public boolean splitActive;
        public int ratioPct = 50;
        public String slot0Pkg = "";
        public String slot1Pkg = "";
    }

    public static SplitResult splitActionDetailed(int action, int arg, String pkg, String cls) {
        SplitResult res = new SplitResult();
        IBinder b = getService();
        if (b == null) return res;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(action);
            d.writeInt(arg);
            d.writeString(pkg != null ? pkg : "");
            d.writeString(cls != null ? cls : "");
            if (b.transact(35, d, r, 0)) {
                res.ok = r.readInt() == 1;
                if (r.dataAvail() >= 8) {
                    res.splitActive = r.readInt() == 1;
                    res.ratioPct = r.readInt();
                    String s0 = r.readString();
                    String s1 = r.readString();
                    res.slot0Pkg = s0 != null ? s0 : "";
                    res.slot1Pkg = s1 != null ? s1 : "";
                }
            }
            return res;
        } catch (Throwable ignored) {
            return res;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static boolean splitAction(int action, int arg, String pkg, String cls) {
        return splitActionDetailed(action, arg, pkg, cls).ok;
    }

    public static final class TaskSnapshotData {
        public Bitmap bitmap;
        public Rect bounds;
        public boolean ownBitmap;
    }

    private static volatile boolean sHwBufSnapshotBlocked = false;

    public static TaskSnapshotData captureTaskSnapshot(int taskId, String pkg, boolean live) {
        if (!sHwBufSnapshotBlocked) {
            TaskSnapshotData hw = captureTaskSnapshotInternal(taskId, pkg, live, false);
            if (hw != null) return hw;
        }
        return captureTaskSnapshotInternal(taskId, pkg, live, true);
    }

    private static TaskSnapshotData captureTaskSnapshotInternal(int taskId, String pkg, boolean live, boolean forceJpeg) {
        IBinder b = getService();
        if (b == null) return new TaskSnapshotData();
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        HardwareBuffer hb = null;
        try {
            int flags = (live ? 1 : 0) | (forceJpeg ? 2 : 0);
            d.writeInt(taskId);
            d.writeString(pkg != null ? pkg : "");
            d.writeInt(flags);
            if (!b.transact(44, d, r, 0) || r.dataAvail() < 4) {
                if (!forceJpeg) {
                    sHwBufSnapshotBlocked = true;
                    return null;
                }
                return new TaskSnapshotData();
            }
            TaskSnapshotData out = new TaskSnapshotData();
            int hasBounds = r.readInt();
            if (hasBounds == 1 && r.dataAvail() >= 16) {
                out.bounds = new Rect(r.readInt(), r.readInt(), r.readInt(), r.readInt());
            }
            if (r.dataAvail() < 4) return out;
            int snapType = r.readInt();
            if (snapType == 1) {
                int csOrd = r.readInt();
                hb = HardwareBuffer.CREATOR.createFromParcel(r);
                if (hb != null && !hb.isClosed() && hb.getWidth() > 0 && hb.getHeight() > 0) {
                    ColorSpace.Named[] names = ColorSpace.Named.values();
                    ColorSpace cs = ColorSpace.get(
                            (csOrd >= 0 && csOrd < names.length) ? names[csOrd] : ColorSpace.Named.SRGB);
                    Bitmap bmp = Bitmap.wrapHardwareBuffer(hb, cs);
                    if (bmp != null) {
                        out.bitmap = bmp;
                        out.ownBitmap = true;
                        return out;
                    }
                }
                if (!forceJpeg) {
                    sHwBufSnapshotBlocked = true;
                    return null;
                }
            } else if (snapType == 2) {
                byte[] bytes = r.createByteArray();
                if (bytes != null && bytes.length > 0) {
                    Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                    if (bmp != null) {
                        out.bitmap = bmp;
                        out.ownBitmap = true;
                    }
                }
            }
            return out;
        } catch (Throwable t) {
            if (!forceJpeg) {
                sHwBufSnapshotBlocked = true;
                return null;
            }
            return new TaskSnapshotData();
        } finally {
            if (hb != null && !hb.isClosed()) {
                try { hb.close(); } catch (Throwable ignored) {}
            }
            d.recycle();
            r.recycle();
        }
    }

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
    public static int toggleTaskFreeform(int taskId, String pkg, int enableFreeform) {
        IBinder b = getService();
        if (b == null) return -1;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(taskId);
            d.writeString(pkg != null ? pkg : "");
            d.writeInt(enableFreeform);
            b.transact(36, d, r, 0);
            return r.readInt();
        } catch (Throwable ignored) {
            return -1;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static final int MIRROR_SIDE_OFF = 0;
    public static final int MIRROR_SIDE_ALIGN_LEFT = 1;
    public static final int MIRROR_SIDE_ALIGN_RIGHT = 2;
    public static final int MIRROR_SIDE_CENTER_DUAL = 3;

    public static final String DEFAULT_MIRROR_PRESETS = com.extbridge.helper.sky0458.model.MirrorOptions.DEFAULT_PRESETS;

    public static final String[] MIRROR_THEME_KEYS = {
            "night", "oled", "frost", "cyber", "emerald", "amber", "custom"
    };
    public static final String[] MIRROR_THEME_TITLES = {
            "极夜深蓝", "OLED纯黑", "晨雾浅白", "赛博紫青", "翡翠墨绿", "暖暮琥珀", "自定义颜色"
    };

    public static final String[] MIRROR_SPEED_LABELS = {
            "0.9x 精细", "1.4x 标准", "1.9x 流畅", "2.6x 极速", "3.4x 飞快"
    };
    public static final float[] MIRROR_SPEED_MULTS = com.extbridge.helper.sky0458.model.MirrorOptions.SPEED_MULTS;

    public static final String[] MIRROR_WIDGET_RATIO_LABELS = com.extbridge.helper.sky0458.model.MirrorOptions.RATIO_LABELS;

    public static final class MirrorTheme {
        public final String id;
        public final String name;
        public final int bgColor;
        public final int headerBgColor;
        public final int cardBgColor;
        public final int cardStrokeColor;
        public final int widgetBgColor;
        public final int pillBgColor;
        public final int accentBtnColor;
        public final int titleColor;
        public final int subColor;
        public final int accentColor;
        public final boolean lightMode;

        public MirrorTheme(String id, String name, int bgColor, int headerBgColor, int cardBgColor,
                int cardStrokeColor, int widgetBgColor, int pillBgColor, int accentBtnColor,
                int titleColor, int subColor, int accentColor, boolean lightMode) {
            this.id = id;
            this.name = name;
            this.bgColor = bgColor;
            this.headerBgColor = headerBgColor;
            this.cardBgColor = cardBgColor;
            this.cardStrokeColor = cardStrokeColor;
            this.widgetBgColor = widgetBgColor;
            this.pillBgColor = pillBgColor;
            this.accentBtnColor = accentBtnColor;
            this.titleColor = titleColor;
            this.subColor = subColor;
            this.accentColor = accentColor;
            this.lightMode = lightMode;
        }
    }

    public static MirrorTheme resolveMirrorTheme(String id, int customBg) {
        if ("oled".equals(id)) {
            return new MirrorTheme("oled", "OLED纯黑",
                    0xFF000000, 0xFF0A0D14, 0xE60D111A, 0x38475569, 0xB3090D14,
                    0xFF181E29, 0xFF1D4ED8, 0xFFFFFFFF, 0xFF94A3B8, 0xFF60A5FA, false);
        }
        if ("frost".equals(id)) {
            return new MirrorTheme("frost", "晨雾浅白",
                    0xFFF1F5F9, 0xFFE2E8F0, 0xF2FFFFFF, 0x3864748B, 0xE6FFFFFF,
                    0xFFE2E8F0, 0xFF2563EB, 0xFF0F172A, 0xFF475569, 0xFF0284C7, true);
        }
        if ("cyber".equals(id)) {
            return new MirrorTheme("cyber", "赛博紫青",
                    0xFF110722, 0xFF190C33, 0xDE1E1038, 0x4CA855F7, 0x99190D30,
                    0xFF2E1065, 0xFF7C3AED, 0xFFFDF4FF, 0xFFD8B4FE, 0xFF22D3EE, false);
        }
        if ("emerald".equals(id)) {
            return new MirrorTheme("emerald", "翡翠墨绿",
                    0xFF031410, 0xFF062019, 0xDE0A241E, 0x4C10B981, 0x99071C17,
                    0xFF134E4A, 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0, 0xFF34D399, false);
        }
        if ("amber".equals(id)) {
            return new MirrorTheme("amber", "暖暮琥珀",
                    0xFF180E06, 0xFF241509, 0xDE29180B, 0x4CF59E0B, 0x99201207,
                    0xFF451A03, 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A, 0xFFFBBF24, false);
        }
        if ("custom".equals(id)) {
            int opaqueBg = 0xFF000000 | (customBg & 0x00FFFFFF);
            int r = (opaqueBg >> 16) & 0xFF;
            int g = (opaqueBg >> 8) & 0xFF;
            int b = opaqueBg & 0xFF;
            float luma = (0.299f * r + 0.587f * g + 0.114f * b) / 255f;
            boolean light = luma > 0.58f;
            if (light) {
                int hdr = blendColor(opaqueBg, 0xFFCBD5E1, 0.22f);
                int card = 0xEAFFFFFF;
                return new MirrorTheme("custom", "自定义浅色",
                        opaqueBg, hdr, card, 0x3864748B, 0xDEFFFFFF,
                        0xFFE2E8F0, 0xFF2563EB, 0xFF0F172A, 0xFF475569, 0xFF0284C7, true);
            } else {
                int hdr = blendColor(opaqueBg, 0xFFFFFFFF, 0.08f);
                int cardRgb = blendColor(opaqueBg, 0xFFFFFFFF, 0.11f) & 0x00FFFFFF;
                int wRgb = blendColor(opaqueBg, 0xFFFFFFFF, 0.07f) & 0x00FFFFFF;
                int pill = blendColor(opaqueBg, 0xFFFFFFFF, 0.18f);
                return new MirrorTheme("custom", "自定义深色",
                        opaqueBg, hdr, 0xDC000000 | cardRgb, 0x44FFFFFF, 0x9E000000 | wRgb,
                        pill, 0xFF2563EB, 0xFFF8FAFC, 0xFFCBD5E1, 0xFF38BDF8, false);
            }
        }
        return new MirrorTheme("night", "极夜深蓝",
                0xFF060A14, 0xFF0D1526, 0xDE0F172A, 0x4294A3B8, 0x990F172A,
                0xFF1E293B, 0xFF312E81, 0xFFF8FAFC, 0xFFCBD5E1, 0xFF38BDF8, false);
    }

    private static int blendColor(int c1, int c2, float ratio) {
        int r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
        int r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = c2 & 0xFF;
        int r = Math.max(0, Math.min(255, Math.round(r1 + (r2 - r1) * ratio)));
        int g = Math.max(0, Math.min(255, Math.round(g1 + (g2 - g1) * ratio)));
        int b = Math.max(0, Math.min(255, Math.round(b1 + (b2 - b1) * ratio)));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    public static final String[] MIRROR_PRESET_KEYS = com.extbridge.helper.sky0458.model.MirrorOptions.PRESET_KEYS;

    public static final String[] MIRROR_PRESET_TITLES = {
            "大数字时钟",
            "电池温压详情",
            "Wi-Fi 与信号",
            "蓝牙与外设",
            "音频通道与音量",
            "媒体播放与切歌",
            "日历与近期日程",
            "内存与系统负载",
            "实时网速监控",
            "存储与亮度信息",
            "专注番茄钟",
            "快捷桌面便签",
            "镜像快捷控制台",
            "主屏最低亮度"
    };

    public static final String[] MIRROR_PRESET_DESCS = {
            "超大时间 + 日期星期（高对比醒目字号）",
            "电量百分比、快充功耗、电池温度与电压",
            "当前 Wi-Fi 名称、连接速率与信号强度",
            "蓝牙开关状态与已连接耳机/键鼠名称",
            "实时输出通道 + 触控音量加减与静音",
            "当前媒体曲目/App + 上一曲/播放暂停/下一曲",
            "读取系统日历近两日日程提醒",
            "实时可用 RAM 内存占比条 + 系统运行负载",
            "每秒实时下行 ↓ / 上行 ↑ 网络吞吐速率",
            "机身存储可用空间 GB + 系统当前亮度状态",
            "25 分钟倒计时专注钟，支持边栏直接启停/重置",
            "自定义文字待办/会议备忘，随时在控制台修改",
            "边栏直达快捷按钮：切回 DeX / 切换对齐方位 / 切换键鼠 / 最低亮度",
            "一键把平板/手机主屏亮度压至硬件最低（省电护眼），再点恢复"
    };

    public static String getOemInjectHint() {
        String brand = (android.os.Build.MANUFACTURER + " " + android.os.Build.BRAND).toLowerCase(java.util.Locale.ROOT);
        if (brand.contains("xiaomi") || brand.contains("redmi") || brand.contains("poco")) {
            return "Xiaomi HyperOS 请前往「开发者选项」开启「USB 调试（安全设置）」以允许外接屏模拟点击与键鼠注入。";
        }
        if (brand.contains("oppo") || brand.contains("oneplus") || brand.contains("realme")) {
            return "ColorOS 请前往「开发者选项」底部开启「禁止权限监控」以允许外接屏输入注入。";
        }
        if (brand.contains("vivo") || brand.contains("iqoo")) {
            return "OriginOS 请前往「开发者选项」开启「USB 调试（安全设置）/ 模拟点击」权限。";
        }
        return "请前往系统「开发者选项」开启允许模拟点击 / USB 安全调试设置。";
    }

    public static int mirrorPresetIndex(String key) {
        if (key == null) return -1;
        for (int i = 0; i < MIRROR_PRESET_KEYS.length; i++) {
            if (MIRROR_PRESET_KEYS[i].equals(key)) return i;
        }
        return -1;
    }

    public static String mirrorPresetTitle(String key) {
        int idx = mirrorPresetIndex(key);
        return idx >= 0 ? MIRROR_PRESET_TITLES[idx] : String.valueOf(key);
    }

    public static String mirrorSideModeLabel(int sideMode) {
        if (sideMode == MIRROR_SIDE_OFF) return "纯黑居中";
        if (sideMode == MIRROR_SIDE_ALIGN_RIGHT) return "靠右/靠下 · 融合大边栏";
        if (sideMode == MIRROR_SIDE_CENTER_DUAL) return "主屏居中 · 双信息条";
        return "靠左/靠上 · 融合大边栏";
    }

    public static int setMirrorSideMode(int mode) {
        IBinder b = getService();
        if (b == null) return -1;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(mode);
            b.transact(38, d, r, 0);
            return r.readInt();
        } catch (Throwable ignored) {
            return -1;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static MirrorTelemetry getMirrorTelemetry() {
        MirrorTelemetry mt = new MirrorTelemetry();
        IBinder b = getService();
        if (b == null) return mt;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            if (b.transact(39, d, r, 0)) {
                mt.valid = true;
                String ar = r.readString();
                String ad = r.readString();
                String mp = r.readString();
                int ms = r.readInt();
                String ttl = r.readString();
                String sub = r.readString();
                String cal = r.readString();
                String bat = r.readString();
                String wif = r.readString();
                if (ar != null && !ar.isEmpty()) mt.audioRoute = ar;
                if (ad != null) mt.audioDetail = ad;
                if (mp != null) mt.mediaPkg = mp;
                mt.mediaState = ms;
                if (ttl != null) mt.mediaTitle = ttl;
                if (sub != null) mt.mediaSubtitle = sub;
                if (cal != null) mt.calendarText = cal;
                if (bat != null) mt.battDetail = bat;
                if (wif != null) mt.wifiDetail = wif;
            }
        } catch (Throwable ignored) {
        } finally {
            d.recycle();
            r.recycle();
        }
        return mt;
    }

    public static boolean ensureAppWidgetPermission() {
        return simpleCall(40) == 1;
    }

    public static void sendSideTouch(int actionMasked, float sx, float sy) {
        IBinder b = getService();
        if (b == null) return;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(actionMasked);
            d.writeFloat(sx);
            d.writeFloat(sy);
            b.transact(41, d, r, 0);
        } catch (Throwable ignored) {
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static int[] sendCapturedMirrorMouse(int actionType, float a1, float a2, float a3) {
        IBinder b = getService();
        if (b == null) return new int[]{0, 0, 0};
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(actionType);
            d.writeFloat(a1);
            d.writeFloat(a2);
            d.writeFloat(a3);
            if (b.transact(42, d, r, 0)) {
                return new int[]{r.readInt(), r.readInt(), r.readInt()};
            }
        } catch (Throwable ignored) {
        } finally {
            d.recycle();
            r.recycle();
        }
        return new int[]{0, 0, 0};
    }

    public static int[] notifyMirrorEdgeHover(float px, float py) {
        IBinder b = getService();
        if (b == null) return new int[]{0, 0, 0};
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeFloat(px);
            d.writeFloat(py);
            if (b.transact(43, d, r, 0)) {
                return new int[]{r.readInt(), r.readInt(), r.readInt()};
            }
        } catch (Throwable ignored) {
        } finally {
            d.recycle();
            r.recycle();
        }
        return new int[]{0, 0, 0};
    }

    private static int simpleCall(int code) {
        IBinder b = getService();
        if (b == null) return -1;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            b.transact(code, d, r, 0);
            return r.readInt();
        } catch (Throwable t) {
            return -1;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    private static void simpleOneWay(int code) {
        IBinder b = getService();
        if (b == null) return;
        Parcel d = obtainInterfaceParcel();
        try {
            b.transact(code, d, null, IBinder.FLAG_ONEWAY);
        } catch (Throwable ignored) {
        } finally {
            d.recycle();
        }
    }
}
