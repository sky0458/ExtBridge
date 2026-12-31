import com.extbridge.daemon.domain.*;
import com.extbridge.daemon.repo.*;
import com.extbridge.daemon.model.*;
import com.extbridge.daemon.service.*;
import java.util.*;
public final class SystemRuntimePolicyTest{
    private static int passed;
    private static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);passed++;System.out.println("PASS "+name);}
    private static final class Sys implements SystemRuntimeRepository{
        long now;boolean wifi=true,bt=true,airplane,power,dim;int uid,display=42,grantCalls,commands,settingsTarget=-1;
        String action="";List<String> effects=new ArrayList<>();
        public long uptime(){return now;}
        public boolean wifiEnabled(){return wifi;}
        public boolean bluetoothEnabled(){return bt;}
        public boolean airplaneEnabled(){return airplane;}
        public boolean powerSaveEnabled(){return power;}
        public String command(String... args){commands++;return args[1].equals("wifi")?"Wifi is connected to \"fixture-net\"":"mActiveDevice: AA:BB (fixture-bt)";}
        public boolean screenDimmed(){return dim;}
        public boolean setScreenDim(int a){dim=a==1;effects.add("dim");return true;}
        ToggleControl control(String n,boolean current){effects.add("prepare:"+n);return new ToggleControl(){public boolean enabled(){effects.add("read:"+n);return current;}public void set(boolean b){effects.add(n+":"+b);}};}
        public ToggleControl wifiControl(){return control("wifi",wifi);}
        public ToggleControl bluetoothControl(){return control("bt",bt);}
        public ToggleControl powerControl(){return control("power",power);}
        public void setAirplane(boolean t){effects.add("airplane:"+t);}
        public int virtualDisplayId(){return display;}
        public void launchSettings(String a,int id){action=a;settingsTarget=id;}
        public int verifiedHelperUid(){return uid;}
        public boolean grantWidget(){grantCalls++;return true;}
    }
    private static final class Tele implements MirrorTelemetryRepository{
        long now;int calls;AudioOutputFacts f=new AudioOutputFacts();
        public long uptime(){return now;}
        public AudioOutputFacts audio(){calls++;return f;}
        public String mediaDump(){return "package=paused.app\nstate=PAUSED\nmetadata: description=Paused, Artist\npackage=com.android.server.telecom\nstate=PLAYING\nmetadata: description=Call, null\npackage=playing.app\nstate=PLAYING\nmetadata: description=Track, null\npackage=playing2.app\nstate=PLAYING\nmetadata: description=Later, Sub";}
        public BatteryOutputFacts battery(){BatteryOutputFacts b=new BatteryOutputFacts();b.source=3;b.temp10=325;b.voltageMv=4120;return b;}
        public String wifiDetail(){return "120 Mbps · -45 dBm";}
        List<CalendarEntry> entries=new ArrayList<>();int visited;long start,end;
        public long epochMillis(){return 1735689600000L;}
        public void visitCalendar(long start,long end,java.util.function.Predicate<CalendarEntry> next){
            this.start=start;this.end=end;visited=0;for(CalendarEntry e:entries){visited++;if(!next.test(e))break;}
        }
    }
    private static final class Journal implements BrightnessBackupRepository {
        String value;boolean reject;List<String> events;
        Journal(List<String> events){this.events=events;}
        public boolean exists(){return value!=null;}
        public String read(){return value;}
        public boolean write(String line){events.add("journal");if(reject)return false;value=line;return true;}
        public boolean clear(){events.add("clear");value=null;return true;}
    }
    private static final class Platform implements ScreenBrightnessRepository{
        List<String> events;boolean selected,restoreWorks=true;int level=88;int restored=-1,mode=-1;
        Platform(List<String> events){this.events=events;}
        public boolean selectedExternalAccepted(){events.add("selected");return selected;}
        public BrightnessMeasurement measurement(){BrightnessMeasurement m=new BrightnessMeasurement();m.current=.4f;return m;}
        public BrightnessRecord recordBeforeDim(float f){return new BrightnessRecord(1,level,f);}
        public int readCurrentSetting(){return level;}
        public void applyDim(float minimum){events.add("dim");level=1;}
        public void restore(int l,int m,float f){events.add("restore");restored=l;mode=m;if(restoreWorks)level=l;}
        public void restoreFocusIfNeeded(){events.add("focus");}
    }
    public static void main(String[] args){
        Sys s=new Sys();SystemRuntimeService sys=new SystemRuntimeService(new SystemRuntimeDomain(s));
        check(sys.status().ssid.isEmpty()&&s.commands==0,"initial status cache before 2500 ms");
        s.now=2500;LegacySystemStatus x=sys.status();
        check(x.ssid.equals("fixture-net")&&x.bluetoothName.equals("fixture-bt")&&s.commands==2,"system radio labels parsed at original cadence");
        s.now=4999;sys.status();check(s.commands==2,"no radio subprocess before cache expiry");
        check(sys.action(1,-1,"")&&s.effects.equals(List.of("prepare:wifi","read:wifi","wifi:false")),"WiFi toggle prepares manager and reads current state");
        s.effects.clear();check(sys.action(2,1,"")&&s.effects.equals(List.of("prepare:bt","bt:true")),"explicit Bluetooth value does not read state");
        s.effects.clear();check(sys.action(4,-1,"")&&s.effects.equals(List.of("prepare:power","read:power","power:true")),"power toggle uses same prepared controller");
        sys.status();check(s.commands==4,"v1 system action clears radio cache");
        check(!sys.action(5,1,"evil.intent")&&s.settingsTarget==-1,"arbitrary Settings action rejected");
        check(sys.action(5,1,"android.settings.WIFI_SETTINGS")&&s.settingsTarget==42,"allowlisted external Settings route");
        check(sys.action(5,0,"android.settings.SETTINGS")&&s.settingsTarget==0,"explicit default Settings route");
        s.display=-1;check(sys.action(5,1,"android.settings.action.MANAGE_OVERLAY_PERMISSION")&&s.settingsTarget==0,"legacy no-VD Settings fallback preserved");
        check(!sys.grantWidget()&&s.grantCalls==0,"unverified peer may not reach widget binder");
        s.uid=9;check(sys.grantWidget()&&s.grantCalls==1,"verified peer reaches exact widget permission adapter");
        check(sys.action(6,1,"")&&sys.status().screenDimmed==1,"brightness command/status shares state");
        Tele t=new Tele();MirrorTelemetryService tele=new MirrorTelemetryService(new MirrorTelemetryDomain(t));
        check(tele.status().audioRoute.equals("平板外放")&&t.calls==0,"initial telemetry defaults");
        t.now=1800;t.f.dump="HDMI bt_a2dp";t.f.currentVolume=5;t.f.maxVolume=10;
        LegacyTelemetryStatus ts=tele.status();
        check(ts.audioRoute.equals("HDMI / DP 外接音频")&&ts.audioDetail.equals("媒体音量 50% (5/10)"),"original audio priority and percent");
        check(ts.mediaPkg.equals("playing.app")&&ts.mediaState==3&&ts.mediaTitle.equals("Track")&&ts.mediaSubtitle.isEmpty(),"media scoring excludes telecom, tie retains first");
        check(ts.battery.equals("AC快充 · 32.5℃ · 4.12V")&&ts.calendar.equals("近两日暂无日历日程")&&ts.wifi.equals("120 Mbps · -45 dBm"),"telemetry formatted nullable fields and battery bit priority");
        ts.mediaTitle="mutation";t.now=3599;check(tele.status().mediaTitle.equals("Track")&&t.calls==1,"cache result defensive copy within 1800ms");
        t.now=3600;t.f.dump="";t.f.managerPresent=true;t.f.hasBt=true;t.f.hasUsb=true;t.f.extraDeviceName="fixture";t.f.muted=true;
        ts=tele.status();check(ts.audioRoute.equals("蓝牙 · fixture")&&ts.audioDetail.equals("静音 (0%)")&&t.calls==2,"connected-device fallback audio ordering");
        t.now=5400;t.entries=List.of(new CalendarEntry("past",t.epochMillis()-3600001,0),new CalendarEntry(" ",t.epochMillis(),0),new CalendarEntry("first",t.epochMillis(),1),new CalendarEntry("second",t.epochMillis()+10000,0),new CalendarEntry("third",t.epochMillis()+20000,0));
        ts=tele.status();check(ts.calendar.contains(" 全天 first")&&ts.calendar.contains(" second")&&!ts.calendar.contains("third")&&t.visited==4&&t.end-t.start==48L*3600L*1000L,"calendar policy skips past timed/blank, limits two, original 48h window");
        List<String> events=new ArrayList<>();Journal j=new Journal(events);Platform p=new Platform(events);ScreenDimDomain d=new ScreenDimDomain(new BrightnessDomain(j),p);
        check(!d.set(1)&&events.equals(List.of("selected")),"no accepted external target prevents dim and journal");
        events.clear();p.selected=true;j.reject=true;check(!d.set(1)&&events.equals(List.of("selected","journal"))&&p.level==88,"failed journal prevents physical setting change");
        events.clear();j.reject=false;check(d.set(1)&&d.dimmed()&&d.restorePending()&&events.equals(List.of("selected","journal","dim","journal","focus"))&&j.value.equals("1|88|0.4|1\n"),"durable journal precedes dim and records applied level");
        events.clear();p.level=120;check(d.set(0)&&p.level==120&&!d.restorePending()&&events.equals(List.of("clear")),"later visible user setting is not overwritten");
        p.level=88;d.set(1);p.restoreWorks=false;events.clear();check(!d.set(0)&&d.restorePending()&&!d.dimmed()&&j.value!=null&&events.equals(List.of("restore")),"unverified restore retains journal for recovery");
        p.restoreWorks=true;events.clear();ScreenDimDomain restart=new ScreenDimDomain(new BrightnessDomain(j),p);restart.restoreOrphan();
        check(p.level==88&&p.mode==1&&!restart.restorePending()&&events.equals(List.of("restore","clear")),"new owner restores orphan from durable backup");
        System.out.println("PASS "+passed+" system, telemetry and brightness domain cases");
    }
}
