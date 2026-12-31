import com.extbridge.daemon.domain.*;
import com.extbridge.daemon.repo.*;
import com.extbridge.daemon.model.*;
import com.extbridge.daemon.service.*;
import java.util.*;
public final class AppCompatCursorPolicyTest{
    static int n;
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);n++;System.out.println("PASS "+name);}
    static final class Fake implements AppCompatRepository{
        Map<String,Integer> persisted=new HashMap<>();boolean rewrite,launch=true;
        int desktop=7,mirror;List<String> trace=new ArrayList<>();
        public AppRuleSnapshot load(){return new AppRuleSnapshot(new HashMap<>(persisted),rewrite);}
        public void save(Map<String,Integer> m){persisted=new HashMap<>(m);trace.add("save");}
        public String shell(String... a){trace.add(String.join(" ",a));return a.length>2&&a[2].contains("dumpsys platform_compat")?"ChangeId(254631730; packageOverrides={com.fixture.stale=enabled}":"";}
        public LaunchTarget prepare(String pkg){trace.add("prepare:"+pkg);return launch?(id,mode)->trace.add("launch:"+id+":"+mode):null;}
        public int desktopId(){return desktop;}public int mirrorMode(){return mirror;}public void notifyHelper(){trace.add("notify");}
    }
    public static void main(String[] args){
        Fake f=new Fake();AppCompatService svc=new AppCompatService(new AppCompatDomain(f));
        f.persisted.put("com.fixture.app",1);svc.load();
        check(f.trace.isEmpty()&&svc.mode("com.fixture.app")==1,"load existing app mode never resets unrelated global compat");
        f.trace.clear();check(!svc.set("com.android.settings",1,1)&&f.trace.isEmpty(),"protected system Settings and own helper excluded from app override");
        check(!AppCompatService.allowedPackage("bad'pkg")&&!AppCompatService.allowedPackage("com.extbridge.helper.sky0458"),"package syntax and fork helper fence");
        check(svc.set("com.fixture.app",1,1)&&f.trace.indexOf("prepare:com.fixture.app")<f.trace.indexOf("save")&&f.trace.indexOf("save")<f.trace.indexOf("am force-stop com.fixture.app")&&f.trace.indexOf("am force-stop com.fixture.app")<f.trace.indexOf("am compat enable --no-kill 254631730 com.fixture.app")&&f.trace.indexOf("launch:7:1")<f.trace.indexOf("notify"),"explicit restart order prepare/save/stop/override/relaunch/notify");
        check(f.trace.contains("am compat enable --no-kill 174042936 com.fixture.app")&&f.trace.contains("am compat disable --no-kill 236283604 com.fixture.app"),"landscape mode original compat id sets");
        f.trace.clear();svc.apply("com.fixture.app",1,false);check(f.trace.isEmpty(),"owned repeated same mode no duplicate shell commands");
        f.mirror=1;f.trace.clear();svc.set("com.fixture.phone",2,1);
        check(f.trace.contains("am force-stop com.fixture.phone")&&!f.trace.contains("launch:7:2")&&f.trace.contains("am compat disable --no-kill 254631730 com.fixture.phone")&&f.trace.contains("am compat enable --no-kill 236283604 com.fixture.phone"),"mirror restart preserves stop but declines DeX relaunch; portrait compatibility ids");
        f.trace.clear();svc.restoreOwned();
        check(f.trace.size()==2&&f.trace.stream().allMatch(x->x.contains("am compat reset-all"))&&svc.mode("com.fixture.app")==1&&svc.mode("com.fixture.phone")==2,"restore only owner-applied overrides, leave persisted rules");
        f.trace.clear();svc.restoreOwned();check(f.trace.isEmpty(),"duplicate owner restore no effect");
        f.persisted.clear();for(int i=0;i<512;i++)f.persisted.put("com.fixture.a"+i,1);svc.load();
        f.trace.clear();check(!svc.set("com.fixture.new",1,0)&&svc.modes().size()==512&&f.trace.equals(List.of("prepare:com.fixture.new")),"512 rules cap, no write on rejected new rule");
        f.trace.clear();check(svc.set("com.fixture.a0",0,0)&&svc.modes().size()==511&&f.trace.contains("save"),"existing rule may be removed at cap");
        f.persisted.clear();f.persisted.put("com.fixture.old",3);svc.load();f.trace.clear();svc.clearFreeform("com.fixture.old");
        check(svc.mode("com.fixture.old")==0&&f.trace.equals(List.of("save")),"deprecated freeform record removed when explicitly restoring fullscreen");
        f.trace.clear();svc.resetAll();check(svc.modes().isEmpty()&&f.trace.get(0).equals("save")&&f.trace.stream().anyMatch(x->x.contains("com.fixture.stale"))&&f.trace.contains("notify"),"explicit reset-all retains old recovery of discovered stale override");
        check(MirrorCursorTimingDomain.hideDelay(10000,true)==3000&&MirrorCursorTimingDomain.hideDelay(7799,false)==500&&MirrorCursorTimingDomain.hideDelay(7800,false)==0,"auto-hide due, active and near threshold timing");
        check(MirrorCursorTimingDomain.hideDelay(0,false)==8000&&MirrorCursorTimingDomain.pollDelay(499)==16&&MirrorCursorTimingDomain.pollDelay(500)==50&&MirrorCursorTimingDomain.pollDelay(1999)==50&&MirrorCursorTimingDomain.pollDelay(2000)==150,"old cursor adaptive poll and 8000ms idle timings");
        System.out.println("PASS "+n+" app compatibility and cursor timing cases");
    }
}
