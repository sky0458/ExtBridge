import com.extbridge.daemon.model.*;
import com.extbridge.daemon.repo.*;
import com.extbridge.daemon.domain.*;
import com.extbridge.daemon.service.*;
import java.util.*;
public final class TaskWindowSplitTest{
    static int count;
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);count++;System.out.println("PASS "+name);}
    static String rect(TaskRect r){return r==null?"-":r.left+","+r.top+","+r.right+","+r.bottom;}
    static final class Window implements TaskWindowRepository {
        boolean available=true,wct=true;int mode=5;TaskRect bounds=new TaskRect(0,0,800,600);List<String> trace=new ArrayList<>();
        public boolean available(){return available;}public int windowingMode(int id){return mode;}public TaskRect bounds(int id){return bounds;}
        public boolean applyTransaction(int id,Boolean top,int m,TaskRect r){trace.add("wct:"+top+":"+m+":"+rect(r));return wct;}
        public void setWindowingModeFallback(int id,int m){trace.add("mode:"+m);}
        public void clearAlwaysOnTopFallback(int id){trace.add("clear");}
        public void resize(int id,TaskRect r){trace.add("resize:"+rect(r));}
        public void moveToDisplay(int id){trace.add("move");}
        public void enableResizeable(int id){trace.add("resizeable");}
        public boolean bringSplitFront(int id,TaskRect r){return id>0;}
        public boolean remove(int id){return id>0;}
    }
    static class Split implements SplitRuntimeRepository,SplitPlatformRepository{
        int display=7,launcher=-1;long now=3000;boolean available=true;
        Map<String,Integer> tasks=new HashMap<>();List<String> trace=new ArrayList<>();List<Runnable> posts=new ArrayList<>();List<SplitTaskCandidate> running=List.of(),recent=List.of();
        public int displayId(){return display;}public boolean available(){return available;}public boolean hasLaunchIntent(String p){return !"no-launch".equals(p);}
        public int findLauncher(){return launcher;}
        public List<SplitTaskCandidate> candidates(boolean r){return r?recent:running;}
        public boolean launch(String p,String cls,TaskRect b,boolean l){trace.add("launch:"+(l?"launcher":p));return true;}
        public long uptime(){return now;}
        public boolean protectedPackage(String p){return "protected".equals(p);}
        public boolean allowedCompat(String p){return p!=null&&!protectedPackage(p);}
        public boolean allowedLaunch(String p,String c){return !"denied".equals(c);}
        public boolean allowedTask(int id,String p,boolean b){return Objects.equals(tasks.get(p),id);}
        public int findTask(String p){return tasks.getOrDefault(p,-1);}
        public int mode(String p){return "freeform".equals(p)?3:1;}
        public int taskWindowMode(int id){return 1;}
        public TaskRect taskBounds(int id){return null;}
        public TaskRect splitBounds(int slot,float r){return new TaskRect(slot*500,0,slot*500+500,700);}
        public float clampRatio(float r){return Math.max(.25f,Math.min(.75f,r));}
        public int width(){return 1000;}public int height(){return 700;}
        public void compat(String p,int mode,boolean force){trace.add("compat:"+p+":"+mode);}
        public void fullscreen(int id,boolean sync){trace.add("full:"+id);}
        public void multiWindow(int id,TaskRect b,boolean force){trace.add("multi:"+id+":"+rect(b)+":"+force);}
        public boolean bringFront(int id,TaskRect b){trace.add("front:"+id);return true;}
        public void post(Runnable cb,long delay){trace.add("post:"+delay);posts.add(cb);}
        public void notifyHelper(){trace.add("notify");}
        public boolean switchTask(int id,String p){trace.add("switch:"+id);return true;}
    }
    public static void main(String[] args){
        Window w=new Window();TaskWindowService win=new TaskWindowService(new TaskWindowDomain(w));
        win.multiWindow(3,w.bounds,true);
        check(w.trace.equals(List.of("move","resizeable","wct:false:1:-","wct:false:6:-","resize:0,0,798,600","resize:0,0,800,600")),"native multi-window leaves prior freeform, WCT mode and SF two-pixel resize order");
        w.trace.clear();w.wct=false;win.forceMode(3,1);
        check(w.trace.equals(List.of("wct:null:1:-","mode:1")),"WCT mode failure uses exact legacy fallback");
        w.trace.clear();w.wct=true;w.mode=6;win.detachFullscreen(3,true,800,600);
        check(w.trace.equals(List.of("resize:0,0,798,600","resize:0,0,800,600","wct:false:1:0,0,0,0")),"full-screen detach resizes in multiwindow before blank fullscreen bounds");
        check(rect(TaskWindowDomain.nudge(new TaskRect(10,0,100,100))).equals("8,0,100,100")&&rect(TaskWindowDomain.nudge(new TaskRect(0,0,60,100))).equals("0,0,60,98"),"nudge geometry preserves small/offset cases");
        w.trace.clear();w.available=false;win.multiWindow(3,w.bounds,true);check(w.trace.isEmpty(),"unavailable task manager no side effects");
        Split p=new Split();SplitDesktopService s=new SplitDesktopService(new SplitDesktopDomain(p,p));
        p.display=-1;check(!s.action(1,1,"a",null)&&p.trace.isEmpty(),"split requires selected target");
        p.display=7;check(!s.action(1,1,"protected",null)&&!s.action(1,1,"a","denied")&&!s.action(1,1,"no-launch",null)&&!s.active(),"split package, launch component and launch-intent fences");
        p.tasks.put("a",10);check(s.action(1,99,"a",null)&&s.state().task0==10&&s.state().emptySlot==1&&s.halfPicker(),"rejected supplied task id resolves own matching package and leaves half picker");
        check(p.trace.indexOf("launch:launcher")<p.trace.indexOf("compat:a:1")&&p.trace.contains("post:180"),"launcher half precedes selected task and delayed verification");
        p.tasks.put("b",20);check(s.routeSwitch(20,"b")&&s.state().slot1.equals("b")&&!s.halfPicker(),"active split switch fills empty slot");
        check(s.action(2,10,"a",null)&&s.state().slot1.equals("a")&&s.state().slot0.isEmpty(),"same package moved not duplicated");
        check(s.action(4,99,null,null)&&s.state().ratio==.75f&&s.action(5,0,null,null)&&s.state().slot0.equals("a"),"ratio clamp and slot swap update actual state");
        p.trace.clear();List<Runnable> pending=new ArrayList<>(p.posts);s.clear();for(Runnable cb:pending)cb.run();check(p.trace.isEmpty()&&!s.active(),"stale verify callbacks no effects after split clear");
        p.running=List.of(new SplitTaskCandidate(0,31,"remote"),new SplitTaskCandidate(7,32,"selected"),new SplitTaskCandidate(7,33,"protected"));
        p.tasks.put("remote",31);p.tasks.put("selected",32);
        check(s.action(3,1,null,null)&&s.state().slot0.equals("selected")&&s.state().slot1.equals("remote"),"auto split prioritizes selected display then running fallback");
        p.trace.clear();s.exit(true);check(!s.active()&&p.trace.indexOf("full:31")<p.trace.indexOf("full:32")&&p.trace.contains("switch:32"),"exit restores slot1 then slot0 and focuses original primary");
        p.running=List.of(new SplitTaskCandidate(0,31,"remote"));p.recent=List.of(new SplitTaskCandidate(0,41,"freeform"));p.tasks.put("freeform",41);
        check(s.action(3,1,null,null)&&s.state().slot1.equals("freeform"),"auto split recent fallback");
        p.trace.clear();s.detach("freeform",41);check(s.active()&&s.state().emptySlot==1&&!p.trace.contains("full:41"),"leaving configured freeform preserves mode and repopulates half picker");
        p.tasks.put("third",50);check(s.routeLaunch("third",null,false)==1&&s.state().slot1.equals("third"),"legacy launch routes into current empty slot");
        p.trace.clear();check(s.routeLaunch("new",null,false)==-1&&!s.active()&&p.trace.contains("full:31"),"third unrelated launch exits full split then continues original launch");
        System.out.println("PASS "+count+" task window and split lifecycle cases");
    }
}
