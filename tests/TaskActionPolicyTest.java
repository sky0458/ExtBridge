import com.extbridge.daemon.model.*;
import com.extbridge.daemon.repo.*;
import com.extbridge.daemon.domain.*;
import com.extbridge.daemon.service.*;
import java.util.*;
public final class TaskActionPolicyTest{
    static int count;
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);count++;System.out.println("PASS "+name);}
    static final class Fake implements TaskActionRuntimeRepository,TaskActionPlatformRepository{
        int desktop=7,side=8,external=9,mirror,input=1,launchRoute=-1,launcher=-1;
        long now=20000,generation=1;boolean allowed=true,taskAllowed=true,split,available=true,launchAvailable=true,recents=true,component=true,packageStart=true,suspended;
        Map<String,Integer> ids=new HashMap<>();Map<Integer,Integer> windows=new HashMap<>();List<RunningTaskFact> tasks=new ArrayList<>();
        List<String> trace=new ArrayList<>();List<Runnable> callbacks=new ArrayList<>();
        public int desktopId(){return desktop;}public int sideId(){return side;}public int externalId(){return external;}public int mirrorMode(){return mirror;}public int inputMode(){return input;}
        public boolean suspended(){return suspended;}public boolean schedulerAvailable(){return true;}public boolean fullscreenPolicy(){return true;}public long uptime(){return now;}
        public boolean allowedLaunch(String p,String c){return allowed;}public boolean allowedTask(int t,String p,boolean protect){trace.add("auth:"+protect);return taskAllowed;}
        public int findTask(String p){return ids.getOrDefault(p,-1);}public int launcherTask(){return launcher;}
        public int mode(String p){return 1;}public int windowMode(int id){return windows.getOrDefault(id,1);}
        public void applyCompat(String p,int mode,boolean force){trace.add("compat:"+p+":"+force);}public void clearDeprecatedFreeform(String p){trace.add("clear:"+p);}
        public boolean splitActive(){return split;}public SplitDesktopState splitState(){return new SplitDesktopState(split,.5f,"com.fixture.a","com.fixture.b",1,2,-1,0);}
        public long lastSplitAction(){return 0;}
        public int routeLaunch(String p,String cls,boolean launcher){trace.add("splitLaunch");return launchRoute;}
        public boolean routeSwitch(int id,String p){trace.add("splitSwitch:"+id);return false;}
        public void exitSplit(boolean f){trace.add("exit");split=false;}public void detachSplit(String p,int y){trace.add("detach:"+p+":"+y);}
        public void fullscreen(int id,boolean sync){trace.add("full:"+id+":"+sync);}
        public boolean removeRaw(int id){trace.add("remove:"+id);return true;}
        public void postLease(Runnable r,long delay){trace.add("postLease:"+delay);long lease=generation;callbacks.add(()->{if(lease==generation)r.run();});}
        public void focus(int id){trace.add("focus:"+id);}public void reassertDisplay0(){trace.add("reassert");}public void notifyHelper(){trace.add("notify");}
        public String shell(String... a){trace.add(String.join(" ",a));return "";}
        public boolean available(){return available;}public boolean launchAvailable(){return launchAvailable;}public boolean packageLaunchAvailable(){return launchAvailable;}
        public List<RunningTaskFact> running(){return tasks;}
        public boolean launchComponent(String p,String c,int id,int mode){trace.add("component:"+p+":"+id);return component;}
        public boolean launchPackage(String p,int id,int mode){trace.add("package:"+p+":"+id);return packageStart;}
        public boolean recents(int tid,int id,int mode){trace.add("recents:"+tid+":"+id);return recents;}
        public void move(int tid,int id){trace.add("move:"+tid+":"+id);}
        public boolean rescueSide(int id){trace.add("rescue:"+id);return true;}
        public boolean helperTopDisplay0(){return false;}
    }
    static RunningTaskFact t(String pkg,int did,int tid,int mode,boolean visible){return new RunningTaskFact(did,tid,pkg,visible,false,mode,"Launcher","");}
    public static void main(String[] args){
        Fake f=new Fake();TaskActionService s=new TaskActionService(new TaskActionDomain(f,f));
        f.allowed=false;check(!s.launch("com.fixture.app","X")&&f.trace.isEmpty(),"launch authorization before split or platform");
        f.allowed=true;f.launchRoute=1;check(s.launch("com.fixture.app","X")&&f.trace.equals(List.of("splitLaunch")),"existing split route consumes launch");
        f.trace.clear();f.launchRoute=-1;f.ids.put("com.fixture.app",3);f.windows.put(3,5);
        check(s.launch("com.fixture.app","X")&&f.trace.equals(List.of("splitLaunch","full:3:true","compat:com.fixture.app:false","component:com.fixture.app:7","postLease:120","postLease:180")),"component launch restores existing task before launching, schedules selected focus");
        f.trace.clear();f.desktop=10;f.callbacks.get(0).run();check(f.trace.isEmpty(),"old launch focus callback never redirects to replacement display");
        f.desktop=7;f.callbacks.get(0).run();check(f.trace.equals(List.of("focus:7")),"same current lease retains legitimate deferred focus");
        f.trace.clear();f.generation++;f.callbacks.get(0).run();check(f.trace.isEmpty(),"same desktop ID reused in new generation rejects old focus");
        f.taskAllowed=true;f.recents=true;f.trace.clear();
        check(s.switchTask(3,"com.fixture.app")&&f.trace.equals(List.of("auth:false","splitSwitch:3","compat:com.fixture.app:false","move:3:7","full:3:true","recents:3:7","postLease:180")),"authorized switch move/fullscreen/recents order");
        f.recents=false;f.trace.clear();check(s.switchTask(3,"com.fixture.app")&&f.trace.contains("package:com.fixture.app:7"),"recents failure falls back to same package on selected display");
        f.trace.clear();f.taskAllowed=false;check(!s.remove(3)&&f.trace.equals(List.of("auth:true")),"task deletion requires strict authority before remove");
        f.trace.clear();check(s.liveMode(3,"com.fixture.app",1)==-2&&!f.trace.stream().anyMatch(v->v.startsWith("move:")),"freeform enable remains explicitly forbidden");
        f.taskAllowed=true;f.split=true;f.trace.clear();check(s.liveMode(3,"com.fixture.app",0)==0&&f.trace.contains("detach:com.fixture.app:3")&&f.trace.contains("clear:com.fixture.app")&&f.trace.contains("full:3:true"),"live fullscreen restoration detaches split and clears obsolete freeform setting");
        f.trace.clear();f.side=8;f.mirror=1;s.rescue(99);check(f.trace.isEmpty(),"non-owned side target rescue rejected");
        s.rescue(8);check(f.trace.equals(List.of("rescue:8","reassert")),"owned side target rescue retains display0 reassert");
        f.trace.clear();f.suspended=true;s.rescue(8);check(f.trace.isEmpty(),"suspended lease denies side rescue");
        f.suspended=false;f.mirror=0;f.tasks=List.of(t("com.fixture.front",7,1,1,true),t("com.extbridge.helper.sky0458",7,2,1,true),t("com.fixture.back",7,3,1,true),t("com.fixture.unrelated",10,4,1,true));
        check(s.collect(7).equals(List.of(3,1)),"rebuild migration collects owned tasks bottom-to-top, not Helper/other display");
        f.split=false;f.trace.clear();f.tasks=List.of(t("com.miui.home",10,45,1,true));s.sanitize(false);check(f.trace.isEmpty(),"ordinary home cleanup never touches unrelated displays");
        f.now+=16000;f.trace.clear();f.tasks=List.of(t("com.miui.home",0,1,1,true),t("com.miui.home",7,43,1,true));s.sanitize(false);
        check(f.trace.indexOf("remove:43")<f.trace.indexOf("am force-stop com.miui.home")&&f.trace.contains("am start -a android.intent.action.MAIN -c android.intent.category.HOME --display 0"),"owned leak cleanup removes before restart and restores original display0 home");
        f.trace.clear();s.sanitize(false);check(f.trace.isEmpty(),"owned home cleanup keeps adaptive time backoff");
        f.now+=60000;f.external=-1;f.trace.clear();s.sanitize(true);check(f.trace.isEmpty(),"no selected external lease blocks even startup home cleanup");
        System.out.println("PASS "+count+" task action, authority, owned-rescue and home-cleanup cases");
    }
}
