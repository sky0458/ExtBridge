package com.extbridge.daemon.domain;
import com.extbridge.daemon.model.*;
import com.extbridge.daemon.repo.MirrorTelemetryRepository;
import java.util.*;
import java.text.SimpleDateFormat;
/** Legacy read-only telemetry priority, formatting and refresh cadence. */
public final class MirrorTelemetryDomain {
    private final MirrorTelemetryRepository repo;
    private volatile long lastRefresh;
    private volatile LegacyTelemetryStatus cached=empty();
    public MirrorTelemetryDomain(MirrorTelemetryRepository repo){this.repo=repo;}
    public static LegacyTelemetryStatus empty(){LegacyTelemetryStatus r=new LegacyTelemetryStatus();r.audioRoute="平板外放";
        r.audioDetail=r.mediaPkg=r.mediaTitle=r.mediaSubtitle=r.calendar=r.battery=r.wifi="";return r;}
    public static String audioRoute(AudioOutputFacts f){
        String devStr=f.dump!=null?f.dump.trim().toLowerCase():"";
        String btName=f.bluetoothName!=null?f.bluetoothName:"";
        if(devStr.contains("hdmi")||devStr.contains("aux_digital"))return "HDMI / DP 外接音频";
        if(devStr.contains("bt_a2dp")||devStr.contains("ble_headset")||devStr.contains("bt_sco"))return btName.isEmpty()?"蓝牙音频设备":("蓝牙 · "+btName);
        if(devStr.contains("usb"))return "USB-C 外置声卡";
        if(devStr.contains("wired")||devStr.contains("headphone")||devStr.contains("headset"))return "有线耳机";
        if(devStr.contains("speaker")||f.managerPresent){
            if(devStr.isEmpty()){
                if(f.hasBt)return f.extraDeviceName.isEmpty()?"蓝牙音频":("蓝牙 · "+f.extraDeviceName);
                if(f.hasUsb)return "USB 音频";
                if(f.hasWired)return "有线耳机";
                if(f.hasHdmi)return "HDMI 外接音频";
            }
            return "平板扬声器";
        }
        return "平板外放";
    }
    public static String audioDetail(AudioOutputFacts f){return f.muted?"静音 (0%)":("媒体音量 "+Math.round(f.currentVolume*100f/f.maxVolume)+"% ("+f.currentVolume+"/"+f.maxVolume+")");}
    public static MediaOutputFacts media(String ms){
        MediaOutputFacts r=new MediaOutputFacts();
        if(ms==null)return r;
                String curPkg = "";
                int curState = 0;
                String curDesc = "";
                String bestPkg = "";
                int bestScore = -1;
                String bestTitle = "";
                String bestSub = "";
                int bestState = 0;

                for (String ln : ms.split("\n")) {
                    String t = ln.trim();
                    if (t.startsWith("package=")) {
                        curPkg = t.substring("package=".length()).trim();
                        curState = 0;
                        curDesc = "";
                    } else if (t.contains("state=PLAYING")) {
                        curState = 3;
                    } else if (t.contains("state=PAUSED")) {
                        curState = 2;
                    } else if (t.contains("state=STOPPED")) {
                        curState = 1;
                    } else if (t.startsWith("metadata:") && t.contains("description=")) {
                        int di = t.indexOf("description=");
                        curDesc = t.substring(di + "description=".length()).trim();
                        if (!curPkg.isEmpty() && !"com.android.server.telecom".equals(curPkg) && !curDesc.isEmpty() && !"null".equals(curDesc)) {
                            int score = (curState == 3 ? 30 : (curState == 2 ? 20 : 10));
                            if (score > bestScore) {
                                bestScore = score;
                                bestPkg = curPkg;
                                bestState = curState;
                                String[] segs = curDesc.split(",");
                                bestTitle = segs.length > 0 ? segs[0].trim() : curDesc;
                                if (segs.length > 1) {
                                    String s1 = segs[1].trim();
                                    bestSub = "null".equals(s1) ? "" : s1;
                                } else {
                                    bestSub = "";
                                }
                            }
                        }
                    }
                }
                if (bestScore >= 0) {
                    r.pkg = bestPkg;
                    r.state = bestState;
                    r.title = bestTitle;
                    r.subtitle = bestSub;
                }

        return r;
    }
    public static String battery(BatteryOutputFacts f){
        if(f==null)return "";
        String src=(f.source&1)!=0?"AC快充":((f.source&2)!=0?"USB供电":((f.source&4)!=0?"无线充电":"电池供电"));
        if(f.temp10>0)src+=String.format(Locale.US," · %.1f℃",f.temp10/10f);
        if(f.voltageMv>1000)src+=String.format(Locale.US," · %.2fV",f.voltageMv/1000f);
        return src;
    }
    public String calendarText(){
        Calendar calStart=Calendar.getInstance();
        long nowEpoch=repo.epochMillis();calStart.setTimeInMillis(nowEpoch);
        calStart.set(Calendar.HOUR_OF_DAY,0);calStart.set(Calendar.MINUTE,0);calStart.set(Calendar.SECOND,0);
        long start=calStart.getTimeInMillis(),end=start+48L*3600L*1000L;
        StringBuilder sb=new StringBuilder();
        SimpleDateFormat tf=new SimpleDateFormat("HH:mm",Locale.CHINA),df=new SimpleDateFormat("MM/dd",Locale.CHINA);
        int[] shown={0};
        repo.visitCalendar(start,end,entry->{
            if(entry.title==null||entry.title.trim().isEmpty())return true;
            if(entry.begin<nowEpoch-3600_000L&&entry.allDay==0)return true;
            if(sb.length()>0)sb.append("\n");
            String when=entry.allDay==1?(df.format(new Date(entry.begin))+" 全天"):tf.format(new Date(entry.begin));
            sb.append(when).append(" ").append(entry.title.trim());
            return ++shown[0]<2;
        });
        return sb.toString();
    }
    public LegacyTelemetryStatus status(){
        long now=repo.uptime();
        if(now-lastRefresh>=1800L){
            lastRefresh=now;
            LegacyTelemetryStatus r=empty();
            try{AudioOutputFacts f=repo.audio();r.audioRoute=audioRoute(f);r.audioDetail=audioDetail(f);}catch(Throwable ignored){}
            try{MediaOutputFacts m=media(repo.mediaDump());r.mediaPkg=m.pkg;r.mediaState=m.state;r.mediaTitle=m.title;r.mediaSubtitle=m.subtitle;}catch(Throwable ignored){}
            try{r.battery=battery(repo.battery());}catch(Throwable ignored){}
            try{r.wifi=repo.wifiDetail();}catch(Throwable ignored){}
            String cal="";
            try{cal=calendarText();}catch(Throwable ignored){}
            r.calendar=cal==null||cal.isEmpty()?"近两日暂无日历日程":cal;
            cached=r;
        }
        LegacyTelemetryStatus c=cached,r=empty();
        r.audioRoute=n(c.audioRoute);r.audioDetail=n(c.audioDetail);r.mediaPkg=n(c.mediaPkg);r.mediaState=c.mediaState;
        r.mediaTitle=n(c.mediaTitle);r.mediaSubtitle=n(c.mediaSubtitle);r.calendar=n(c.calendar);r.battery=n(c.battery);r.wifi=n(c.wifi);
        return r;
    }
    private static String n(String value){return value==null?"":value;}
}
