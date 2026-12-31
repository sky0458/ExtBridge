package com.extbridge.helper.sky0458.controller.components;

/** Original labels and preset descriptions, separate from Binder transport. */
public final class DisplayUiText {
    private DisplayUiText(){}
    public static final int MIRROR_MODE_DEX = 0;

    public static final int MIRROR_MODE_MIRROR = 1;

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

    public static final String[] MIRROR_WIDGET_RATIO_LABELS = com.extbridge.helper.sky0458.model.MirrorOptions.RATIO_LABELS;

    public static String mirrorModeLabel(int mode) {
        return mode == MIRROR_MODE_MIRROR ? "原生镜像" : "DeX 扩展桌面";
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
}
