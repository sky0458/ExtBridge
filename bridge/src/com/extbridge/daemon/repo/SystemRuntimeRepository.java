package com.extbridge.daemon.repo;
public interface SystemRuntimeRepository {
    long uptime();
    boolean wifiEnabled();
    boolean bluetoothEnabled();
    boolean airplaneEnabled();
    boolean powerSaveEnabled();
    String command(String... args);
    boolean screenDimmed();
    boolean setScreenDim(int arg);
    interface ToggleControl { boolean enabled(); void set(boolean target); }
    ToggleControl wifiControl();
    ToggleControl bluetoothControl();
    ToggleControl powerControl();
    void setAirplane(boolean target);
    int virtualDisplayId();
    void launchSettings(String action,int displayId) throws Exception;
    int verifiedHelperUid();
    boolean grantWidget();
}
