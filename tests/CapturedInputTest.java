import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.domain.CapturedMotionDomain;
import com.extbridge.helper.sky0458.repo.CapturedInputRepository;
import com.extbridge.helper.sky0458.service.CapturedInputService;
import java.util.*;
import java.util.concurrent.*;
public final class CapturedInputTest {
    static int checks=0;
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);checks++;System.out.println("PASS "+name);}
    static class Repo implements CapturedInputRepository {
        int stay=1;final List<Integer> actions=new ArrayList<>();
        CapturedDelta last;
        public CapturedMotionSettings settings(){return new CapturedMotionSettings(1f,1440,2560);}
        public int[] send(int a,float x,float y,float z){actions.add(a);last=new CapturedDelta(x,y);return new int[]{stay,0,0};}
    }
    static class Queue extends AbstractExecutorService {
        final Deque<Runnable> tasks=new ArrayDeque<>();boolean stopped;
        public void execute(Runnable r){if(stopped)throw new RejectedExecutionException();tasks.add(r);}
        public void shutdown(){stopped=true;}
        public List<Runnable> shutdownNow(){stopped=true;List<Runnable> out=new ArrayList<>(tasks);tasks.clear();return out;}
        public boolean isShutdown(){return stopped;}
        public boolean isTerminated(){return stopped&&tasks.isEmpty();}
        public boolean awaitTermination(long t,TimeUnit u){return isTerminated();}
        void run(){tasks.removeFirst().run();}
    }
    public static void main(String[] args){
        Repo r=new Repo();CapturedMotionDomain d=new CapturedMotionDomain(r);
        long a=d.offer(2,3);check(a!=0&&d.offer(4,5)==0,"T4 coalescing one active worker");
        CapturedDelta v=d.drain(a);check(v.x==6&&v.y==8,"T4 original signed delta accumulation");
        check(d.drain(a)==null,"T4 idle ends worker");
        long b=d.offer(1,2);d.finish(a);
        check(b!=a&&d.drain(b)!=null,"T4 old worker finally cannot clear new ticket same epoch");
        d.reset();long c=d.offer(9,-2);
        d.reject(b);check(d.drain(b)==null&&d.drain(c).x==9,"T4 reset fences obsolete worker and stale reject");
        CapturedDelta scaled=CapturedMotionDomain.scale(new CapturedDelta(3,4),new CapturedMotionSettings(2f,1440,2560));
        check(Math.abs(scaled.x-7.35f)<.0001f&&Math.abs(scaled.y-9.8f)<.0001f,"T4 exact existing pointer gain");
        d=new CapturedMotionDomain(r);CapturedInputService svc=new CapturedInputService(d);Queue q=new Queue();
        List<Long> exits=new ArrayList<>();
        svc.move(2,1,q,exits::add);svc.move(3,2,q,exits::add);check(q.tasks.size()==1,"T4 service coalesces before worker");
        svc.reset();svc.move(4,3,q,exits::add);q.run();check(r.actions.isEmpty()&&q.tasks.size()==1,"T4 stale queued move does not consume replacement");
        q.run();check(r.actions.equals(List.of(0))&&r.last.x>4&&exits.isEmpty(),"T4 current queued move sent exactly once");
        svc.command(1,0,0,0,q);svc.reset();q.run();
        check(r.actions.equals(List.of(0)),"T4 old queued click dropped after capture reset");
        svc.command(4,2,0,1,q);q.run();check(r.actions.equals(List.of(0,4)),"T4 current scroll keeps action and units");
        r.stay=0;svc.move(2,1,q,exits::add);q.run();
        check(exits.size()==1&&svc.current(exits.get(0)),"T4 current remote exit callback token");
        svc.reset();check(!svc.current(exits.get(0)),"T4 delayed UI exit token invalid after new capture");
        q.shutdown();svc.move(1,2,q,exits::add);check(!svc.command(2,0,0,0,q),"T4 executor rejection no false send");
        System.out.println("TOTAL CAPTURED INPUT "+checks+" checks");
    }
}
