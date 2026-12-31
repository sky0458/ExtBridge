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
    private static final int MIRROR_SIDE_OFF=0,MIRROR_SIDE_ALIGN_RIGHT=2,MIRROR_SIDE_CENTER_DUAL=3;
    private static final int APP_MODE_LAND_FULL=1,APP_MODE_PORT_COMPAT=2;

    public static String appModeBadge(int mode) {
        switch (mode) {
            case APP_MODE_LAND_FULL: return "横屏全屏";
            case APP_MODE_PORT_COMPAT: return "竖屏兼容";
            default: return "";
        }
    }

    public static String appModeLabel(int mode) {
        switch (mode) {
            case APP_MODE_LAND_FULL: return "强制横屏全屏";
            case APP_MODE_PORT_COMPAT: return "竖屏居中兼容";
            default: return "跟随系统默认";
        }
    }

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







    public static String mirrorSideModeLabel(int sideMode) {
        if (sideMode == MIRROR_SIDE_OFF) return "纯黑居中";
        if (sideMode == MIRROR_SIDE_ALIGN_RIGHT) return "靠右/靠下 · 融合大边栏";
        if (sideMode == MIRROR_SIDE_CENTER_DUAL) return "主屏居中 · 双信息条";
        return "靠左/靠上 · 融合大边栏";
    }

}
