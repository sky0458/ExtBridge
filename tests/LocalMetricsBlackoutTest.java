import com.extbridge.helper.sky0458.domain.*;
import com.extbridge.helper.sky0458.repo.*;
import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.model.LocalMetricsFacts.*;
import java.util.*;
import java.util.function.Consumer;

public final class LocalMetricsBlackoutTest {
    static int checks=0;
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);checks++;System.out.println("PASS "+name);}
    static class Metrics implements LocalMetricsRepository {
        Capacity mem=new Capacity(4L<<30,1L<<30),storage=new Capacity(8L<<30,2L<<30);
        Traffic traffic=new Traffic(1000,1024,2048);
        int br=128;boolean brightnessFails;
        public Capacity memory(){return mem;}
        public Traffic traffic(){return traffic;}
        public Capacity storage(){return storage;}
        public int brightness(){if(brightnessFails)throw new IllegalStateException();return br;}
    }
    static class Blackout implements BlackoutRepository {
        boolean active,view,attach=true;
        LegacyStatusRecord st=new LegacyStatusRecord();
        final List<String> trace=new ArrayList<>();final List<Consumer<Boolean>> callbacks=new ArrayList<>();
        public boolean active(){return active;}
        public boolean viewPresent(){return view;}
        public LegacyStatusRecord status(){return st;}
        public boolean attachView(){trace.add("attach");view=attach;return attach;}
        public void setActive(boolean a){trace.add("active="+a);active=a;}
        public void removeView(){trace.add("remove");view=false;}
        public void updateUi(){trace.add("ui");}
        public void notifyUnavailable(){trace.add("unavailable");}
        public void notifyPermissionRequired(){trace.add("permission");}
        public void scheduleDim(boolean on,Consumer<Boolean> reply){trace.add("dim="+on);callbacks.add(reply);}
        public void requestPoll(){trace.add("poll");}
    }
    public static void main(String[] args){
        Metrics m=new Metrics();LocalMetricsDomain d=new LocalMetricsDomain(m);
        check(!LocalMetricsDomain.initial().sampled&&LocalMetricsDomain.initial().memPct==50,"T5 old local metrics initial defaults");
        LocalMetricsSnapshot a=d.sample();
        check(a.sampled&&a.memPct==75&&a.memAvailGb==1&&a.memTotalGb==4&&a.storagePct==75&&a.storageAvailGb==2&&a.brightnessPct==50,"T5 original memory/storage/brightness units");
        check(a.rxRate==0&&a.txRate==0,"T5 no fabricated first sample network rate");
        m.traffic=new Traffic(2000,2048,4096);a=d.sample();
        check(a.rxRate==1024&&a.txRate==2048&&a.rxTotalMb==2048.0/(1024*1024),"T5 traffic delta bytes per second");
        m.traffic=new Traffic(3000,10,20);a=d.sample();check(a.rxRate==0&&a.txRate==0,"T5 network counter reset clamps rate");
        m.mem=null;m.traffic=new Traffic(4000,-1,-1);m.storage=new Capacity(10L<<30,3L<<30);m.brightnessFails=true;a=d.sample();
        check(a.memPct==75&&a.storagePct==70&&a.brightnessPct==50&&a.rxTotalMb==10.0/(1024*1024),"T5 failed subsystem preserves prior value; storage still updated before brightness failure");
        Blackout r=new Blackout();BlackoutDomain b=new BlackoutDomain(r);
        b.set(true);check(r.trace.equals(List.of("unavailable","ui"))&&r.callbacks.isEmpty(),"T5 blackout not available without confirmed DeX");
        r.trace.clear();r.st.connected=true;r.st.vdId=8;r.attach=false;b.set(true);
        check(r.trace.equals(List.of("attach","active=false","ui","permission"))&&r.callbacks.isEmpty(),"T5 blackout permission denial sends no dim");
        r.trace.clear();r.attach=true;b.set(true);
        check(r.trace.equals(List.of("attach","active=true","ui","dim=true")),"T5 attach blackout before requesting dim");
        r.trace.clear();b.set(true);check(r.trace.equals(List.of("ui"))&&r.callbacks.size()==1,"T5 duplicate on no extra dim");
        r.callbacks.get(0).accept(false);
        check(!r.active&&!r.view&&r.trace.contains("remove"),"T5 current denied dim removes blackout");
        r.trace.clear();b.set(true);b.set(false);b.set(true);
        check(r.callbacks.size()==4&&r.active&&r.view,"T5 serial on/off/on retains explicit restore");
        r.callbacks.get(1).accept(false);
        check(r.active&&r.view,"T5 obsolete denial cannot clear new blackout");
        r.callbacks.get(3).accept(false);
        check(!r.active&&!r.view,"T5 newest denial still restores UI");
        System.out.println("TOTAL METRICS BLACKOUT "+checks+" checks");
    }
}
