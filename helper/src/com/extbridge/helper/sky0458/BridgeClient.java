package com.extbridge.helper.sky0458;

import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.IBinder;
import com.extbridge.helper.sky0458.repo.manager.*;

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

    public static class TaskEntry extends com.extbridge.helper.sky0458.model.LegacyTaskRecord {}

    public static class SysStatus extends com.extbridge.helper.sky0458.model.LegacySystemRecord {}

    public static class Status extends com.extbridge.helper.sky0458.model.LegacyStatusRecord {}

    public static class MirrorTelemetry extends com.extbridge.helper.sky0458.model.LegacyTelemetryRecord {}

    public static void setOnBinderReady(Runnable r){com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.setOnBinderReady(r);}
    public static void removeOnBinderReady(Runnable r){com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.removeOnBinderReady(r);}
    public static void setBinder(IBinder b){com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.setBinder(b);}
    public static void requestBinder(android.content.Context ctx){com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.requestBinder(ctx);}
    public static IBinder getService(){return com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.getService();}

    public static Status getStatus(){
        return com.extbridge.helper.sky0458.repo.manager.LegacyStatusRepository.read(new Status());
    }

    public static int toggleInput(){return LegacyInputWireRepository.toggleInput();}

    public static int setInputMode(int mode){return LegacyInputWireRepository.setInputMode(mode);}

    public static void sendBack(){LegacyInputWireRepository.sendBack();}
    public static void relaunchLauncher(){LegacyTaskWireRepository.relaunchLauncher();}
    public static void sendHome(){LegacyInputWireRepository.sendHome();}
    public static void rebuild(){LegacyDisplayWireRepository.rebuild();}

    public static boolean applyConfig(int w, int h, int dpi, float fps, int physModeId) {
        return applyConfig(w, h, dpi, fps, physModeId, -1);
    }

    public static class ApplyResult extends com.extbridge.helper.sky0458.model.LegacyApplyRecord {}

    public static boolean applyConfig(int w, int h, int dpi, float fps, int physModeId, int rot) {
        return applyConfigDetailed(w, h, dpi, fps, physModeId, rot).ok;
    }

    public static ApplyResult applyConfigDetailed(int w, int h, int dpi, float fps, int physModeId, int rot){return LegacyDisplayWireRepository.applyConfigDetailed(w, h, dpi, fps, physModeId, rot, new ApplyResult());}

    public static void shutdownDaemon(android.content.Context ctx){LegacySystemWireRepository.shutdownDaemon(ctx);}

    public static int[] sendMouse(int actionType, float a1, float a2){return LegacyInputWireRepository.sendMouse(actionType, a1, a2);}

    public static void sendKey(int keyCode, int metaState){LegacyInputWireRepository.sendKey(keyCode, metaState);}

    public static void sendAscii(String txt){LegacyInputWireRepository.sendAscii(txt);}

    public static void sendPaste(boolean useCtrlV){LegacyInputWireRepository.sendPaste(useCtrlV);}

    public static boolean launchComponent(String pkg, String cls){return LegacyTaskWireRepository.launchComponent(pkg, cls);}

    public static Bitmap getWallpaperBitmap(boolean force){return LegacyGraphicsWireRepository.getWallpaperBitmap(force);}

    public static List<TaskEntry> getTasks(){return LegacyTaskWireRepository.getTasks(TaskEntry::new);}

    public static boolean switchToTask(int taskId, String pkg){return LegacyTaskWireRepository.switchToTask(taskId, pkg);}

    public static boolean minimizeToExtHome(int taskId, String pkg){return LegacyTaskWireRepository.minimizeToExtHome(taskId, pkg);}

    public static boolean removeTask(int taskId){return LegacyTaskWireRepository.removeTask(taskId);}

    public static SysStatus getSysStatus(){return LegacySystemWireRepository.getSysStatus(new SysStatus());}

    public static boolean execSysAction(int act, int arg, String str){return LegacySystemWireRepository.execSysAction(act, arg, str);}

    public static final int MIRROR_MODE_DEX = 0;
    public static final int MIRROR_MODE_MIRROR = 1;

    public static String mirrorModeLabel(int mode) {
        return mode == MIRROR_MODE_MIRROR ? "原生镜像" : "DeX 扩展桌面";
    }

    public static int setMirrorMode(int mode){return LegacyDisplayWireRepository.setMirrorMode(mode);}

    public static int toggleMirrorMode() {
        return setMirrorMode(-1);
    }

    public static int setFullscreenPolicy(int enable){return LegacyDisplayWireRepository.setFullscreenPolicy(enable);}

    public static int toggleFullscreenPolicy() {
        return setFullscreenPolicy(-1);
    }

    public static int setRotation(int rot){return LegacyDisplayWireRepository.setRotation(rot);}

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

    public static int prepareAppLaunch(String pkg){return LegacyTaskWireRepository.prepareAppLaunch(pkg);}

    public static Map<String, Integer> getAllAppModes(){return LegacyTaskWireRepository.getAllAppModes();}

    public static boolean setAppMode(String pkg, int mode, boolean restart){return LegacyTaskWireRepository.setAppMode(pkg, mode, restart);}

    public static boolean resetAllAppModes(){return LegacyTaskWireRepository.resetAllAppModes();}

    public static final int SPLIT_ASSIGN_LEFT_TOP = 1;
    public static final int SPLIT_ASSIGN_RIGHT_BOTTOM = 2;
    public static final int SPLIT_TOGGLE_QUICK = 3;
    public static final int SPLIT_SET_RATIO = 4;
    public static final int SPLIT_SWAP = 5;
    public static final int SPLIT_EXIT = 6;

    public static final class SplitResult extends com.extbridge.helper.sky0458.model.LegacySplitRecord {}

    public static SplitResult splitActionDetailed(int action, int arg, String pkg, String cls){return LegacyTaskWireRepository.splitActionDetailed(action, arg, pkg, cls, new SplitResult());}

    public static boolean splitAction(int action, int arg, String pkg, String cls) {
        return splitActionDetailed(action, arg, pkg, cls).ok;
    }

    public static final class TaskSnapshotData extends com.extbridge.helper.sky0458.model.LegacySnapshotRecord<Bitmap, Rect> {}

    public static TaskSnapshotData captureTaskSnapshot(int taskId, String pkg, boolean live){return LegacyGraphicsWireRepository.captureTaskSnapshot(taskId, pkg, live, TaskSnapshotData::new);}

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
    public static int toggleTaskFreeform(int taskId, String pkg, int enableFreeform){return LegacyTaskWireRepository.toggleTaskFreeform(taskId, pkg, enableFreeform);}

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

    public static int setMirrorSideMode(int mode){return LegacyDisplayWireRepository.setMirrorSideMode(mode);}

    public static MirrorTelemetry getMirrorTelemetry(){return LegacySystemWireRepository.getMirrorTelemetry(new MirrorTelemetry());}

    public static boolean ensureAppWidgetPermission(){return LegacySystemWireRepository.ensureAppWidgetPermission();}

    public static void sendSideTouch(int actionMasked, float sx, float sy){LegacyInputWireRepository.sendSideTouch(actionMasked, sx, sy);}

    public static int[] sendCapturedMirrorMouse(int actionType, float a1, float a2, float a3){return LegacyInputWireRepository.sendCapturedMirrorMouse(actionType, a1, a2, a3);}

    public static int[] notifyMirrorEdgeHover(float px, float py){return LegacyInputWireRepository.notifyMirrorEdgeHover(px, py);}

}
