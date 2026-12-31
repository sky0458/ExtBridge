package com.extbridge.daemon.repo.manager;
import android.content.*;
import android.database.Cursor;
import android.media.*;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.*;
import java.util.Locale;
import java.util.function.*;
import com.extbridge.daemon.model.*;
import com.extbridge.daemon.repo.MirrorTelemetryRepository;
public final class AndroidMirrorTelemetryRepository implements MirrorTelemetryRepository{
    private final Supplier<Context> context;
    private final Supplier<String> bluetoothName;
    private final Function<String[],String> shell;
    public AndroidMirrorTelemetryRepository(Supplier<Context> context,Supplier<String> bluetoothName,Function<String[],String> shell){
        this.context=context;this.bluetoothName=bluetoothName;this.shell=shell;
    }
    public long uptime(){return SystemClock.uptimeMillis();}
    public AudioOutputFacts audio(){
        AudioOutputFacts f=new AudioOutputFacts();
        AudioManager am=(AudioManager)context.get().getSystemService(Context.AUDIO_SERVICE);
        f.managerPresent=am!=null;
        f.currentVolume=am!=null?am.getStreamVolume(AudioManager.STREAM_MUSIC):0;
        f.maxVolume=am!=null?Math.max(1,am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)):15;
        f.muted=am!=null&&(f.currentVolume==0||am.isStreamMute(AudioManager.STREAM_MUSIC));
        f.dump=shell.apply(new String[]{"sh","-c","dumpsys audio 2>/dev/null | grep -A 8 'STREAM_MUSIC:' | grep 'Devices:' | head -n 1"});
        f.bluetoothName=bluetoothName.get();
        String devStr=f.dump!=null?f.dump.trim().toLowerCase():"";
        boolean recognized=devStr.contains("hdmi")||devStr.contains("aux_digital")||devStr.contains("bt_a2dp")||devStr.contains("ble_headset")||devStr.contains("bt_sco")||devStr.contains("usb")||devStr.contains("wired")||devStr.contains("headphone")||devStr.contains("headset");
        if(am!=null&&!recognized){
                    AudioDeviceInfo[] outs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS);
                    if (outs != null) {
                        for (AudioDeviceInfo d : outs) {
                            if (d == null) continue;
                            int tp = d.getType();
                            if (tp == AudioDeviceInfo.TYPE_HDMI || tp == AudioDeviceInfo.TYPE_HDMI_ARC || tp == 10 || tp == 11) {
                                f.hasHdmi = true;
                            } else if (tp == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || tp == AudioDeviceInfo.TYPE_BLE_HEADSET || tp == AudioDeviceInfo.TYPE_BLE_SPEAKER) {
                                f.hasBt = true;
                                if (d.getProductName() != null) f.extraDeviceName = d.getProductName().toString();
                            } else if (tp == AudioDeviceInfo.TYPE_USB_DEVICE || tp == AudioDeviceInfo.TYPE_USB_HEADSET || tp == AudioDeviceInfo.TYPE_USB_ACCESSORY) {
                                f.hasUsb = true;
                            } else if (tp == AudioDeviceInfo.TYPE_WIRED_HEADSET || tp == AudioDeviceInfo.TYPE_WIRED_HEADPHONES) {
                                f.hasWired = true;
                            }
                        }
                    }

        }
        return f;
    }
    public String mediaDump(){return shell.apply(new String[]{"dumpsys","media_session"});}
    public BatteryOutputFacts battery(){
        Intent bat=context.get()!=null?context.get().registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED)):null;
        if(bat==null)return null;
        BatteryOutputFacts f=new BatteryOutputFacts();f.source=bat.getIntExtra(BatteryManager.EXTRA_PLUGGED,0);
        f.temp10=bat.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,0);f.voltageMv=bat.getIntExtra(BatteryManager.EXTRA_VOLTAGE,0);
        return f;
    }
    public String wifiDetail(){
        // 4. Wi-Fi link speed / RSSI
        String wDet = "";
        try {
            WifiManager wm = (WifiManager) context.get().getSystemService(Context.WIFI_SERVICE);
            if (wm != null && wm.isWifiEnabled()) {
                android.net.wifi.WifiInfo wi = wm.getConnectionInfo();
                if (wi != null && wi.getLinkSpeed() > 0) {
                    wDet = wi.getLinkSpeed() + " Mbps · " + wi.getRssi() + " dBm";
                }
            }
        } catch (Throwable ignored) {}

        return wDet;
    }
    public long epochMillis(){return System.currentTimeMillis();}
    public void visitCalendar(long dayStart,long dayEnd,Predicate<CalendarEntry> next){
        Uri uri=Uri.parse("content://com.android.calendar/instances/when/"+dayStart+"/"+dayEnd);
        try(Cursor c=context.get().getContentResolver().query(uri,new String[]{"title","begin","allDay"},null,null,"begin ASC")){
            if(c!=null)while(c.moveToNext()){
                if(!next.test(new CalendarEntry(c.getString(0),c.getLong(1),c.getInt(2))))break;
            }
        }
    }
}
