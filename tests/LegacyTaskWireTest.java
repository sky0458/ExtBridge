import com.extbridge.daemon.controller.LegacyTaskWireCodec;
import com.extbridge.daemon.domain.LegacyTaskCommandDomain;
import com.extbridge.daemon.model.*;
import com.extbridge.daemon.repo.LegacyTaskCommands;
import com.extbridge.daemon.service.LegacyTaskCommandService;
import java.util.*;
public final class LegacyTaskWireTest {
    static int checks=0;
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);checks++;System.out.println("PASS "+name);}
    static class Repo implements LegacyTaskCommands {
        final List<String> calls=new ArrayList<>();
        boolean half,mirror;
        public boolean useHalfPicker(){return half;}
        public void launchLauncher(){calls.add("launcher");}
        public boolean launchComponent(String p,String c){calls.add("launch="+p+","+c);return true;}
        public List<TaskFacts.Row> tasks(){calls.add("tasks");return List.of(new TaskFacts.Row(12,"x.a",3),new TaskFacts.Row(34,"x.b",9));}
        public boolean switchToTask(int tid,String p){calls.add("switch="+tid+","+p);return false;}
        public boolean removeTask(int tid){calls.add("remove="+tid);return tid==12;}
        public int appMode(String p){calls.add("mode="+p);return 2;}
        public boolean mirrorMode(){return mirror;}
        public void applyAppModeCompat(String p,int mode){calls.add("compat="+p+","+mode);}
        public Map<String,Integer> appModes(){calls.add("modes");Map<String,Integer> m=new LinkedHashMap<>();m.put("x.b",2);m.put("x.z",0);m.put("x.n",null);m.put("x.a",1);return m;}
        public boolean setAppMode(String p,int mode,int restart){calls.add("set="+p+","+mode+","+restart);return mode<2;}
        public void resetAppModes(){calls.add("reset");}
        public boolean splitAction(int action,int arg,String p,String c){calls.add("split="+action+","+arg+","+p+","+c);return action!=0;}
        public LegacySplitStatus splitStatus(){
            LegacySplitStatus s=new LegacySplitStatus();s.active=1;s.ratioPct=40;s.slot0="x.a";s.slot1="";s.sideMode=2;s.sideId=9;
            s.d0W=11;s.d0H=12;s.mirX=13;s.mirY=14;s.mirW=15;s.mirH=16;return s;
        }
        public int setTaskWindowMode(int tid,String p,int enable){calls.add("window="+tid+","+p+","+enable);return -1;}
        public boolean minimize(int tid,String p){calls.add("min="+tid+","+p);return true;}
    }
    static class Reader implements LegacyTaskWireCodec.Reader {
        final List<Object> input;int i;
        Reader(Object...a){input=Arrays.asList(a);}
        public int readInt(){return (Integer)input.get(i++);}
        public String readString(){return (String)input.get(i++);}
    }
    static List<Object> call(LegacyTaskWireCodec c,int code,Object...a){
        Reader r=new Reader(a);List<Object> out=new ArrayList<>();
        boolean used=c.transact(code,r,new LegacyTaskWireCodec.Writer(){
            public void writeInt(int v){out.add(v);}
            public void writeString(String v){out.add(v);}
        });
        if(!used||r.i!=a.length)throw new AssertionError("shape "+code);
        return out;
    }
    public static void main(String[] args){
        Repo r=new Repo();LegacyTaskWireCodec c=new LegacyTaskWireCodec(new LegacyTaskCommandService(new LegacyTaskCommandDomain(r)));
        check(call(c,12).isEmpty()&&r.calls.equals(List.of("min=-1,null")),"T3 v1 12 default launcher minimizes to home");
        r.calls.clear();r.half=true;
        check(call(c,12).isEmpty()&&r.calls.equals(List.of("launcher")),"T3 v1 12 split half picker path");
        r.calls.clear();check(call(c,20,"x.a","X").equals(List.of(1))&&r.calls.equals(List.of("launch=x.a,X")),"T3 v1 20 launch fields");
        r.calls.clear();check(call(c,23).equals(List.of(2,12,"x.a",3,34,"x.b",9))&&r.calls.equals(List.of("tasks")),"T3 v1 23 full task row schema");
        r.calls.clear();check(c.transact(23,new Reader(),null)&&r.calls.isEmpty(),"T3 v1 23 null reply no task query");
        check(call(c,24,20,"x.a").equals(List.of(0))&&call(c,25,12).equals(List.of(1))&&call(c,25,5).equals(List.of(0)),"T3 v1 24/25 preserve backend denial");
        r.calls.clear();check(call(c,30,"x.a").equals(List.of(2))&&r.calls.equals(List.of("mode=x.a","compat=x.a,2")),"T3 v1 30 desktop app compat");
        r.calls.clear();r.mirror=true;check(call(c,30,"x.a").equals(List.of(2))&&r.calls.equals(List.of("mode=x.a")),"T3 v1 30 mirror no app compat");
        check(call(c,31).equals(List.of("x.b=2;x.a=1")),"T3 v1 31 original order, null and zero excluded");
        r.calls.clear();check(call(c,32,"x.a",9,7).equals(List.of(0))&&r.calls.equals(List.of("set=x.a,2,7")),"T3 v1 32 clamp over range and preserve restart int");
        r.calls.clear();check(call(c,32,"x.a",-5,1).equals(List.of(1))&&r.calls.equals(List.of("set=x.a,0,1")),"T3 v1 32 negative mode clamp");
        r.calls.clear();check(call(c,33).equals(List.of(1))&&r.calls.equals(List.of("reset")),"T3 v1 33 explicit legacy reset only");
        check(call(c,35,1,2,"x.a","X").equals(List.of(1,1,40,"x.a","",2,9,11,12,13,14,15,16)),"T3 v1 35 exact 13-field split response");
        r.calls.clear();check(call(c,36,10,null,-1).equals(List.of(-1))&&r.calls.equals(List.of("window=10,null,-1")),"T3 v1 36 freeform toggle and failure wire");
        r.calls.clear();check(call(c,37,10,"x.a").equals(List.of(1))&&r.calls.equals(List.of("min=10,x.a")),"T3 v1 37 minimize");
        check(!LegacyTaskWireCodec.handles(39)&&!c.transact(39,new Reader(),null),"T3 task codec does not consume system telemetry");
        System.out.println("TOTAL TASK WIRE "+checks+" checks");
    }
}
