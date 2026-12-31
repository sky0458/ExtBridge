package com.extbridge.daemon.domain;
import com.extbridge.daemon.model.LegacySystemStatus;
import com.extbridge.daemon.repo.SystemRuntimeRepository;
/** Original v1 system command rules, refresh throttling, settings allowlist and verified widget gate. */
public final class SystemRuntimeDomain {
    private final SystemRuntimeRepository repo;
    private volatile long lastCheck;
    private volatile String ssid="", bluetoothName="";
    public SystemRuntimeDomain(SystemRuntimeRepository repo){this.repo=repo;}
    private void refresh(boolean wifiOn, boolean btOn){
        long now = repo.uptime();
        if (now - lastCheck < 2500L) return;
        lastCheck = now;

        String ssid = "";
        if (wifiOn) {
            try {
                String ws = repo.command("cmd", "wifi", "status");
                int idx = ws.indexOf("Wifi is connected to \"");
                if (idx >= 0) {
                    int s = idx + "Wifi is connected to \"".length();
                    int e = ws.indexOf('"', s);
                    if (e > s) ssid = ws.substring(s, e);
                }
            } catch (Throwable ignored) {}
        }
        this.ssid = ssid;

        String btDev = "";
        if (btOn) {
            try {
                String bs = repo.command("dumpsys", "bluetooth_manager");
                String[] lines = bs.split("\n");
                for (String ln : lines) {
                    String t = ln.trim();
                    if (t.contains("mActiveDevice:") && !t.endsWith("null")) {
                        int sp = t.indexOf('(');
                        int ep = t.indexOf(')', sp + 1);
                        if (sp >= 0 && ep > sp) { btDev = t.substring(sp + 1, ep).trim(); break; }
                    }
                    if (t.startsWith("Connected:") || t.contains("state=CONNECTED")) {
                        int idx = t.indexOf("name=");
                        if (idx >= 0) {
                            int end = t.indexOf(',', idx);
                            btDev = (end > idx ? t.substring(idx + 5, end) : t.substring(idx + 5)).trim();
                            break;
                        }
                    }
                }
            } catch (Throwable ignored) {}
        }
        bluetoothName = btDev;

    }
    public String bluetoothName(){return bluetoothName;}
    public LegacySystemStatus status(){
        boolean wifiOn=false,btOn=false,airplaneOn=false,powerSaveOn=false;
        try{wifiOn=repo.wifiEnabled();}catch(Throwable ignored){}
        try{btOn=repo.bluetoothEnabled();}catch(Throwable ignored){}
        try{airplaneOn=repo.airplaneEnabled();}catch(Throwable ignored){}
        try{powerSaveOn=repo.powerSaveEnabled();}catch(Throwable ignored){}
        refresh(wifiOn,btOn);
        LegacySystemStatus status=new LegacySystemStatus();
        status.wifi=wifiOn?1:0;status.ssid=ssid;
        status.bluetooth=btOn?1:0;status.bluetoothName=bluetoothName;
        status.airplane=airplaneOn?1:0;status.powerSave=powerSaveOn?1:0;
        status.screenDimmed=repo.screenDimmed()?1:0;
        return status;
    }
    public static boolean isAllowedSettingsAction(String action) {
        if (action == null || action.isEmpty()) return false;
        switch (action) {
            case "android.settings.SETTINGS":
            case "android.settings.WIFI_SETTINGS":
            case "android.settings.BLUETOOTH_SETTINGS":
            case "android.settings.DISPLAY_SETTINGS":
            case "android.settings.SOUND_SETTINGS":
            case "android.settings.AIRPLANE_MODE_SETTINGS":
            case "android.settings.BATTERY_SAVER_SETTINGS":
            case "android.settings.CAST_SETTINGS":
            case "android.settings.ACCESSIBILITY_SETTINGS":
            case "android.settings.APPLICATION_DEVELOPMENT_SETTINGS":
            case "android.settings.action.MANAGE_OVERLAY_PERMISSION":
            case "android.settings.APPLICATION_DETAILS_SETTINGS":
            case "android.settings.WIRELESS_SETTINGS":
                return true;
            default:
                return false;
        }
    }
    public boolean action(int act,int arg,String action){
        lastCheck=0L;
        try{
            if(act==6)return repo.setScreenDim(arg);
            else if(act==1){toggle(repo.wifiControl(),arg);return true;}
            else if(act==2){toggle(repo.bluetoothControl(),arg);return true;}
            else if(act==3){boolean current=repo.airplaneEnabled();repo.setAirplane(arg<0?!current:arg==1);return true;}
            else if(act==4){toggle(repo.powerControl(),arg);return true;}
            else if(act==5&&isAllowedSettingsAction(action)){int id=repo.virtualDisplayId();repo.launchSettings(action,arg==0?0:(id>0?id:0));return true;}
        }catch(Throwable ignored){}
        return false;
    }
    private static void toggle(SystemRuntimeRepository.ToggleControl control,int arg){control.set(arg<0?!control.enabled():arg==1);}
    public boolean grantWidget(){return repo.verifiedHelperUid()>0&&repo.grantWidget();}
}
