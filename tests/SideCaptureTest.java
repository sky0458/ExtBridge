import com.extbridge.helper.sky0458.domain.SideCaptureDomain;
import com.extbridge.helper.sky0458.repo.SideCaptureRepository;
import com.extbridge.helper.sky0458.service.SideCaptureService;
import java.util.*;
import java.util.concurrent.*;
public final class SideCaptureTest{
    static void ok(boolean b,String label){if(!b)throw new AssertionError(label);System.out.println("PASS "+label);}
    static final class Repo implements SideCaptureRepository<String>{
        final List<String> starts=new ArrayList<>();
        final BlockingQueue<Boolean> releases=new LinkedBlockingQueue<>();
        public void launch(String ctx){starts.add(ctx);}
        public void releaseDaemonCapture(){releases.add(true);}
    }
    public static void main(String[] args)throws Exception{
        Repo repo=new Repo();SideCaptureService<String> service=new SideCaptureService<>(new SideCaptureDomain<>(repo));
        service.launch(null);ok(repo.starts.isEmpty(),"T5 fallback null context is no-op");
        service.launch("app");ok(repo.starts.equals(List.of("app")),"T5 fallback launch routes via platform port");
        List<String> calls=new ArrayList<>();Object first=new Object(),second=new Object();
        service.publish(first,()->calls.add("first"));service.finishActive();
        service.publish(second,()->calls.add("second"));service.clear(first);service.finishActive();
        ok(calls.equals(List.of("first","second")),"T5 old Activity destroy does not clear replacement capture");
        service.clear(second);service.finishActive();ok(calls.size()==2,"T5 no active fallback receives finish");
        ok(service.watchdogExit(false,false,false)&&!service.watchdogExit(false,false,true)&&!service.watchdogExit(true,false,false)&&!service.watchdogExit(false,true,false),"T5 watchdog checks closing/finishing/pointer capture");
        ok(service.touchExit(true,false,false)&&service.touchExit(false,true,false)&&!service.touchExit(false,true,true)&&!service.touchExit(false,false,false),"T5 finger/stylus release fallback while mouse remains captured");
        ExecutorService exec=Executors.newSingleThreadExecutor();
        try{
            service.releaseAsync(exec);ok(repo.releases.poll(2,TimeUnit.SECONDS)!=null,"T5 capture release sent using active worker");
        }finally{exec.shutdown();}
        service.releaseAsync(exec);ok(repo.releases.poll(2,TimeUnit.SECONDS)!=null,"T5 shutdown worker uses original dedicated fallback thread");
        service.releaseDetached();ok(repo.releases.poll(2,TimeUnit.SECONDS)!=null,"T5 detached Activity exit retains explicit release");
    }
}
