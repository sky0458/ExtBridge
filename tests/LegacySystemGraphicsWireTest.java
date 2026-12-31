import com.extbridge.daemon.controller.*;
import com.extbridge.daemon.domain.*;
import com.extbridge.daemon.model.*;
import com.extbridge.daemon.repo.*;
import com.extbridge.daemon.service.*;
import java.util.*;

public final class LegacySystemGraphicsWireTest {
    static int checks=0;
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);checks++;System.out.println("PASS "+name);}
    static class Repo implements LegacySystemCommands,LegacyGraphicsCommands<String> {
        final List<String> calls=new ArrayList<>();
        final byte[] jpg={1,2,3};
        public LegacySystemStatus status(){calls.add("status");LegacySystemStatus s=new LegacySystemStatus();s.wifi=1;s.ssid="ssid";s.bluetooth=0;s.bluetoothName="bt";s.airplane=1;s.powerSave=0;s.screenDimmed=1;return s;}
        public boolean action(int act,int arg,String v){calls.add("action="+act+","+arg+","+v);return act==6;}
        public LegacyTelemetryStatus telemetry(){
            calls.add("telemetry");LegacyTelemetryStatus t=new LegacyTelemetryStatus();t.audioRoute="a";t.audioDetail="b";t.mediaPkg="c";t.mediaState=3;t.mediaTitle="d";t.mediaSubtitle="e";t.calendar="f";t.battery="g";t.wifi="h";return t;
        }
        public boolean grantWidgetBind(){calls.add("widget");return false;}
        public byte[] wallpaper(boolean force){calls.add("wallpaper="+force);return jpg;}
        public void snapshot(int tid,String pkg,int flags,LegacySnapshotSink<String> sink){
            calls.add("snapshot="+tid+","+pkg+","+flags);
            if(tid<=0){sink.writeInt(0);sink.writeInt(0);return;}
            sink.writeInt(1);sink.writeInt(1);sink.writeInt(2);sink.writeInt(3);sink.writeInt(4);
            if((flags&2)!=0){sink.writeInt(2);sink.writeByteArray(jpg);}
            else {sink.writeInt(1);sink.writeInt(0);sink.writeHardwareBuffer("fixture-buffer");}
            calls.add("released");
        }
    }
    static class Reader implements LegacyGraphicsWireCodec.Reader,LegacySystemWireCodec.Reader {
        final List<Object> v;int i;
        Reader(Object...args){v=Arrays.asList(args);}
        public int readInt(){return (Integer)v.get(i++);}
        public String readString(){return (String)v.get(i++);}
    }
    static class Writer implements LegacySystemWireCodec.Writer,LegacySnapshotSink<String> {
        final List<Object> v=new ArrayList<>();
        public void writeInt(int x){v.add(x);}
        public void writeString(String x){v.add(x);}
        public void writeByteArray(byte[] x){v.add(x);}
        public void writeHardwareBuffer(String x){v.add(x);}
    }
    static List<Object> s(LegacySystemWireCodec c,int code,Object...args){
        Reader r=new Reader(args);Writer w=new Writer();
        if(!c.transact(code,r,w)||r.i!=args.length)throw new AssertionError("system shape "+code);
        return w.v;
    }
    static List<Object> g(LegacyGraphicsWireCodec<String> c,int code,Object...args){
        Reader r=new Reader(args);Writer w=new Writer();
        if(!c.transact(code,r,w)||r.i!=args.length)throw new AssertionError("graphics shape "+code);
        return w.v;
    }
    public static void main(String[] args){
        Repo r=new Repo();LegacySystemWireCodec system=new LegacySystemWireCodec(new LegacySystemCommandService(new LegacySystemCommandDomain(r)));
        LegacyGraphicsWireCodec<String> graphics=new LegacyGraphicsWireCodec<>(new LegacyGraphicsCommandService<>(new LegacyGraphicsCommandDomain<>(r)));
        check(s(system,26).equals(List.of(1,"ssid",0,"bt",1,0,1)),"T3 v1 26 exact seven fields");
        r.calls.clear();check(system.transact(26,new Reader(),null)&&r.calls.isEmpty(),"T3 v1 26 null reply no private observation");
        check(s(system,27,6,1,null).equals(List.of(1))&&s(system,27,77,-1,"x").equals(List.of(0)),"T3 v1 27 backend result preserved");
        check(s(system,39).equals(List.of("a","b","c",3,"d","e","f","g","h")),"T3 v1 39 exact telemetry fields");
        r.calls.clear();check(system.transact(39,new Reader(),null)&&r.calls.isEmpty(),"T3 v1 39 no query for null reply");
        check(s(system,40).equals(List.of(0)),"T3 v1 40 permission denial not fabricated");
        r.calls.clear();check(g(graphics,22,1).equals(List.of(r.jpg))&&r.calls.equals(List.of("wallpaper=true")),"T3 v1 22 wallpaper bytes and force");
        r.calls.clear();check(graphics.transact(22,new Reader(-1),null)&&r.calls.equals(List.of("wallpaper=false")),"T3 v1 22 non-1 flag and null reply legacy side effect");
        r.calls.clear();check(g(graphics,44,5,"x.a",1).equals(List.of(1,1,2,3,4,1,0,"fixture-buffer"))&&r.calls.equals(List.of("snapshot=5,x.a,1","released")),"T3 v1 44 typed synchronous hardware mock");
        r.calls.clear();check(g(graphics,44,5,null,2).equals(List.of(1,1,2,3,4,2,r.jpg))&&r.calls.equals(List.of("snapshot=5,null,2","released")),"T3 v1 44 JPEG mock reply");
        check(g(graphics,44,-1,null,0).equals(List.of(0,0)),"T3 v1 44 absent task shape");
        r.calls.clear();check(graphics.transact(44,new Reader(1,"x.a",0),null)&&r.calls.isEmpty(),"T3 v1 44 null reply does not capture private image");
        check(!graphics.transact(39,new Reader(),null)&&!system.transact(44,new Reader(),null),"T3 unrelated wire not consumed");
        System.out.println("TOTAL SYSTEM GRAPHICS WIRE "+checks+" checks");
    }
}
