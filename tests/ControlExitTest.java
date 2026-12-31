import com.extbridge.helper.sky0458.repo.*;
import com.extbridge.helper.sky0458.domain.*;
import com.extbridge.helper.sky0458.model.BridgeRuntimeHooks;
import com.extbridge.helper.sky0458.service.*;
import java.util.*;
public final class ControlExitTest{
    static void ok(boolean b,String label){if(!b)throw new AssertionError(label);System.out.println("PASS "+label);}
    static final class Exit implements BridgeExitRepository<String>{
        List<String> calls=new ArrayList<>();int waits;boolean running=true,failShutdown;String active="service";
        BridgeRuntimeHooks hooks=new BridgeRuntimeHooks(){
            public boolean destroyed(){return false;}
            public void refresh(){}
            public void edgeCapture(boolean e){}
            public boolean prepareExit(){calls.add("prepare");return true;}
            public void stopSelf(){calls.add("stopSelf");}
        };
        public void markStopping(){calls.add("stopping");}
        public void finishCapture(){calls.add("capture");}
        public String applicationContext(String c){calls.add("appCtx");return "app";}
        public String runningContext(){return active;}
        public BridgeRuntimeHooks runningHooks(){return running?hooks:null;}
        public void stopPrivateAdb(String c){calls.add("adb="+c);}
        public void cancelNotification(String c){calls.add("notification");}
        public void finishTasks(String c){calls.add("tasks");}
        public boolean binderReady(){return ++waits>2;}
        public void shutdownDaemon(String c){calls.add("shutdown="+c);if(failShutdown)throw new IllegalStateException();}
        public void sleep(long ms){calls.add("sleep="+ms);}
        public void worker(Runnable task){calls.add("worker");task.run();}
        public void terminateProcess(){calls.add("terminate");}
    }
    static final class Dock implements DockControlRepository<String>{
        Boolean live;boolean preference;List<String> calls=new ArrayList<>();
        public Boolean liveValue(){return live;}
        public boolean preference(String c){calls.add("read");return preference;}
        public void write(String c,boolean v){calls.add("write="+v);}
        public void apply(boolean v){calls.add("apply="+v);}
    }
    static final class Control implements ControlCommandRepository<String,String>{
        boolean live=true,descriptor=true;int mode=1;List<String> calls=new ArrayList<>();
        public boolean stopping(){return false;}
        public boolean live(String b){calls.add("ping");return live;}
        public boolean descriptor(String b){calls.add("descriptor");return descriptor;}
        public void bind(String b){calls.add("bind");}
        public void start(String c){calls.add("start");}
        public void refresh(String c){calls.add("refresh");}
        public void exit(String c){calls.add("exit");}
        public boolean dockEnabled(String c){return true;}
        public void dock(String c,boolean v){calls.add("dock="+v);}
        public int toggleInput(){calls.add("toggle");return mode;}
        public void rebuild(){calls.add("rebuild");}
        public void home(){calls.add("home");}
        public int mirrorSide(int n){calls.add("side="+n);return n;}
        public int mirror(int n){calls.add("mirror="+n);return 1;}
        public void split(int a,int arg,String p,String c){calls.add("split="+a+","+arg+","+p+","+c);}
        public int rotate(int n){calls.add("rotation="+n);return n;}
    }
    public static void main(String[] args){
        Exit e=new Exit();new BridgeExitService<>(new BridgeExitDomain<>(e)).exit("ctx");
        ok(e.calls.equals(List.of("stopping","capture","appCtx","adb=app","prepare","tasks","worker","sleep=200","sleep=200","shutdown=app","sleep=160","stopSelf","sleep=80","terminate")),"T5 explicit exit preserves stop gate/cleanup/task/daemon/process ordering");
        e=new Exit();e.running=false;e.failShutdown=true;new BridgeExitService<>(new BridgeExitDomain<>(e)).exit(null);
        ok(e.calls.equals(List.of("stopping","capture","adb=service","notification","tasks","worker","sleep=200","sleep=200","shutdown=service","sleep=160","sleep=80","terminate")),"T5 absent service notification fallback and shutdown failure still cleanup");
        Dock d=new Dock();DockControlService<String> dock=new DockControlService<>(new DockControlDomain<>(d));
        ok(dock.enabled(null)&&d.calls.isEmpty()&&!dock.enabled("app")&&d.calls.equals(List.of("read")),"T5 absent dock live value uses default or preferences");
        d.live=true;d.calls.clear();ok(dock.enabled("app")&&d.calls.isEmpty(),"T5 live dock value before saved preference");
        dock.set("app",false);ok(d.calls.equals(List.of("write=false","apply=false")),"T5 persist dock before live update");
        d.calls.clear();dock.set(null,true);ok(d.calls.equals(List.of("apply=true")),"T5 contextless dock update has no preference write");
        Control r=new Control();ControlCommandService<String,String> s=new ControlCommandService<>(new ControlCommandDomain<>(r));
        r.descriptor=false;s.binderPush("app","cb");ok(r.calls.equals(List.of("ping","descriptor")),"T5 control invalid descriptor never binds");
        r.descriptor=true;r.calls.clear();s.binderPush("app","cb");ok(r.calls.equals(List.of("ping","descriptor","bind","start","refresh")),"T5 control Binder fallback validates and installs before refresh");
        r.calls.clear();s.toggleInput("app",mode->r.calls.add("status="+mode));ok(r.calls.equals(List.of("toggle","status=1","refresh")),"T5 toggle UI acknowledgment before refresh");
        r.mode=-1;r.calls.clear();s.toggleInput("app",mode->{throw new AssertionError();});ok(r.calls.equals(List.of("toggle","refresh")),"T5 failed toggle sends no success toast but refreshes");
        r.calls.clear();int next=s.mirror("app",2,()->{r.calls.add("decode");return -1;});ok(next==1&&r.calls.equals(List.of("side=2","decode","mirror=-1","refresh")),"T5 mirror side command precedes main mode decode and refresh");
        r.calls.clear();s.rotation("app",270);s.rotation("app",-9);ok(r.calls.equals(List.of("rotation=3","refresh","rotation=-1","refresh")),"T5 rotation maps legacy degrees and negative cycle");
        r.calls.clear();s.split("app",3,0,null,null);s.rebuild();s.home();ok(r.calls.equals(List.of("split=3,0,null,null","refresh","rebuild","home")),"T5 split defaults and legacy rebuild/home no invented side effects");
    }
}
