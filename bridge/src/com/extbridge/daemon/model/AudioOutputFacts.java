package com.extbridge.daemon.model;
public final class AudioOutputFacts {
    public int currentVolume,maxVolume=15;
    public boolean muted,managerPresent,hasHdmi,hasBt,hasUsb,hasWired;
    public String dump="",bluetoothName="",extraDeviceName="";
}
