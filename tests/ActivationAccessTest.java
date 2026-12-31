import com.extbridge.helper.sky0458.domain.*;
import com.extbridge.helper.sky0458.repo.*;
import com.extbridge.helper.sky0458.service.*;
import java.util.*;
import java.util.function.Consumer;

public final class ActivationAccessTest {
    static void ok(boolean condition,String label){
        if(!condition)throw new AssertionError(label);
        System.out.println("PASS "+label);
    }
    static final class Fake implements ShizukuAccessRepository<String>{
        boolean alive,granted,old,rationale,installed;int uid=-1;Runnable observer;Consumer<Boolean> callback;
        public void bindUiCallbacks(Runnable o,Consumer<Boolean> c){observer=o;callback=c;}
        public void unbindUiCallbacks(){observer=null;callback=null;}
        public boolean installed(String context){return context!=null&&installed;}
        public boolean binderAlive(){return alive;}
        public boolean preV11(){return old;}
        public boolean permissionGranted(){return granted;}
        public boolean showRationale(){return rationale;}
        public int remoteUid(){return uid;}
        public boolean requestPermissionIfPossible(){return alive&&!old&&!rationale;}
        public boolean openAppOrWebsite(String c){return c!=null&&installed;}
    }
    public static void main(String[] args){
        Fake f=new Fake();
        ShizukuAccessService<String> s=new ShizukuAccessService<>(new ShizukuAccessDomain<>(f));
        ok(!s.readyAndGranted()&&!s.requestPermissionIfPossible(),"T5 Shizuku unavailable does not imply readiness");
        f.granted=true;ok(!s.readyAndGranted(),"T5 stale grant without alive Binder does not imply readiness");
        f.alive=true;ok(s.readyAndGranted(),"T5 live granted Binder is ready");
        f.granted=false;f.rationale=true;ok(!s.readyAndGranted()&&s.showRationale()&&!s.requestPermissionIfPossible(),"T5 Shizuku refusal remains explicit");
        f.installed=true;f.uid=2000;ok(s.installed("app")&&s.remoteUid()==2000&&s.openAppOrWebsite("app"),"T5 Shizuku typed status and explicit user entry");
        List<String> log=new ArrayList<>();s.bindUiCallbacks(()->log.add("state"),x->log.add("grant="+x));
        f.observer.run();f.callback.accept(false);
        ok(log.equals(List.of("state","grant=false")),"T5 Shizuku callback route preserves refusal");
        s.unbindUiCallbacks();ok(f.observer==null&&f.callback==null,"T5 Shizuku unbind clears callback ownership");
    }
}
