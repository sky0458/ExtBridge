package com.extbridge.helper.sky0458.model;
/** Original persisted option values; titles/visual theme rendering remain controller-owned. */
public final class MirrorOptions {
    public static final int WIDGET_HOST_ID=0xEB01;
    private MirrorOptions(){}
    public static final String DEFAULT_PRESETS="clock,battery,wifi,bt,audio,media,screendim";
    public static final String[] PRESET_KEYS={"clock","battery","wifi","bt","audio","media","calendar","perf","netspeed","storage","pomodoro","memo","quickctrl","screendim"};
    public static final float[] SPEED_MULTS={0.9f,1.4f,1.9f,2.6f,3.4f};
    public static final String[] RATIO_LABELS={"自动原比例","方形 1:1","竖屏 3:4","宽屏 16:9","铺满槽位"};
    public static boolean validPreset(String key){for(String option:PRESET_KEYS)if(option.equals(key))return true;return false;}
}
