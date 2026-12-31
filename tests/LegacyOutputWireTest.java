import com.extbridge.daemon.controller.LegacyOutputWireCodec;
import com.extbridge.daemon.domain.LegacyOutputCommandDomain;
import com.extbridge.daemon.repo.LegacyOutputCommands;
import com.extbridge.daemon.model.LegacyOutputStatus;
import com.extbridge.daemon.service.LegacyOutputCommandService;
import java.util.*;

public final class LegacyOutputWireTest {
    static int checks=0;
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);checks++;System.out.println("PASS "+name);}
    static class Repo implements LegacyOutputCommands {
        List<String> trace=new ArrayList<>();
        int mirror,policy,side;
        boolean applyResult=true;
        public LegacyOutputStatus status(){
            trace.add("status");
            LegacyOutputStatus st=new LegacyOutputStatus();
            st.extId=1;st.vdId=2;st.physW=3;st.physH=4;st.physFpsX100=5;st.virtW=6;st.virtH=7;st.virtDpi=8;st.virtFpsX100=9;
            st.inputMode=10;st.cursorX=11;st.cursorY=12;st.lastInputCount=13;st.modesSummary="14";st.renderMode="15";
            st.mirrorMode=16;st.fullscreenPolicy=17;st.rotation=18;st.lastInjectStatus=19;st.splitActive=20;st.splitRatioPct=21;
            st.slot0="22";st.slot1="23";st.sideMode=24;st.sideId=25;st.d0W=26;st.d0H=27;st.mirX=28;st.mirY=29;st.mirW=30;st.mirH=31;
            return st;
        }
        public boolean applyConfig(int w,int h,int d,int fps,int phys,int rot){trace.add("apply="+w+","+h+","+d+","+fps+","+phys+","+rot);return applyResult;}
        public int lastPhysicalResult(){return -3;}
        public int physicalWidth(){return 1920;}
        public int physicalHeight(){return 1080;}
        public int physicalFpsX100(){return 6000;}
        public void rebuild(){trace.add("rebuild");}
        public void setMirrorMode(int req){trace.add("mirror="+req);mirror=req;}
        public int mirrorMode(){return mirror;}
        public void setFullscreenPolicy(int req){trace.add("policy="+req);policy=req;}
        public int fullscreenPolicy(){return policy;}
        public int setRotation(int req){trace.add("rot="+req);return 3;}
        public void setSideMode(int req){trace.add("side="+req);side=req;}
        public int sideMode(){return side;}
        public void beginShutdown(){trace.add("cleanup");}
        public void scheduleExit(){trace.add("exit");}
    }
    static class Reader implements LegacyOutputWireCodec.Reader {
        int[] v;int i;
        Reader(int... v){this.v=v;}
        public int readInt(){return v[i++];}
        public int dataAvail(){return (v.length-i)*4;}
    }
    static final class Result implements LegacyOutputWireCodec.Writer {
        final List<Object> values=new ArrayList<>(); final Repo repo;
        Result(Repo repo){this.repo=repo;}
        public void writeInt(int x){values.add(x);repo.trace.add("write="+x);}
        public void writeString(String x){values.add(x);}
    }
    static List<Object> call(LegacyOutputWireCodec c,Repo repo,int code,int...v){
        Reader r=new Reader(v);Result w=new Result(repo);
        if(!c.transact(code,r,w)||r.i!=v.length)throw new AssertionError("wire consumption "+code);
        return w.values;
    }
    public static void main(String[] args){
        Repo r=new Repo();LegacyOutputWireCodec c=new LegacyOutputWireCodec(new LegacyOutputCommandService(new LegacyOutputCommandDomain(r)));
        List<Object> gold=new ArrayList<>();
        for(int i=1;i<=31;i++)gold.add(i==14||i==15||i==22||i==23?String.valueOf(i):Integer.valueOf(i));
        check(call(c,r,15).equals(gold),"T2 v1 15 all 31 status fields exact types/order");
        r.trace.clear();check(c.transact(15,new Reader(),null)&&r.trace.isEmpty(),"T2 v1 15 null reply does not fetch status");
        r.trace.clear();check(call(c,r,16,1024,768,200,5994,4).equals(List.of(1,-3,1920,1080,6000))&&r.trace.get(0).equals("apply=1024,768,200,5994,4,-1"),"T2 v1 16 old five-field request and reply");
        r.trace.clear();r.applyResult=false;
        check(call(c,r,16,1024,768,200,5994,4,2).equals(List.of(0,-3,1920,1080,6000))&&r.trace.get(0).equals("apply=1024,768,200,5994,4,2"),"T2 v1 16 optional rotation rejection reply preserves physical result");
        r.trace.clear();check(call(c,r,21).equals(List.of(1))&&r.trace.equals(List.of("rebuild","write=1")),"T2 v1 21 rebuild ack");
        r.trace.clear();check(call(c,r,28,-1).equals(List.of(-1))&&r.trace.get(0).equals("mirror=-1"),"T2 v1 28 request preserved for legacy mode policy");
        r.trace.clear();check(call(c,r,29,1).equals(List.of(1))&&r.trace.get(0).equals("policy=1"),"T2 v1 29 policy request");
        r.trace.clear();check(call(c,r,34,-1).equals(List.of(3))&&r.trace.get(0).equals("rot=-1"),"T2 v1 34 rotation current result");
        r.trace.clear();check(call(c,r,38,3).equals(List.of(3))&&r.trace.get(0).equals("side=3"),"T2 v1 38 side result");
        r.trace.clear();check(call(c,r,99).equals(List.of(1))&&r.trace.equals(List.of("cleanup","write=1","exit")),"T2 v1 99 cleanup before ack before exit");
        r.trace.clear();check(c.transact(99,new Reader(),null)&&r.trace.equals(List.of("cleanup","exit")),"T2 v1 99 null reply still shutdown");
        check(!LegacyOutputWireCodec.handles(35)&&!c.transact(35,new Reader(),null),"T2 other opcode untouched");
        System.out.println("TOTAL OUTPUT WIRE "+checks+" checks");
    }
}
