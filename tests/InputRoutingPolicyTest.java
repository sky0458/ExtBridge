import com.extbridge.daemon.domain.*;
import com.extbridge.daemon.repo.*;
import com.extbridge.daemon.model.*;
import com.extbridge.daemon.service.*;
import java.util.*;
import java.util.function.Consumer;
public final class InputRoutingPolicyTest{
    static int n;
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);n++;System.out.println("PASS "+name);}
    static final class Fake implements InputRoutingRepository{
        boolean available=true,remove=true,add=true,target=true,cursor;long now;int desktop=7,mirror,visits,mouseQueries;
        String unique="owned-display";Set<String> removeFails=new HashSet<>(),addFails=new HashSet<>();
        List<String> inputs=new ArrayList<>(),trace=new ArrayList<>();List<Runnable> posts=new ArrayList<>();
        public boolean available(){return available;}public boolean removeAvailable(){return remove;}public boolean addAvailable(){return add;}
        public boolean validTarget(){return target;}public String uniqueId(){return unique;}
        public void visitDevices(Consumer<ExternalInputDevice> cb){visits++;for(String s:inputs)cb.accept(new ExternalInputDevice(s));}
        public boolean cursorDevicePresent(){mouseQueries++;return cursor;}
        public boolean bind(String d,String id){trace.add("add:"+d+":"+id);return !addFails.contains(d);}
        public boolean unbind(String d){trace.add("remove:"+d);return !removeFails.contains(d);}
        public int mirrorMode(){return mirror;}public int desktopId(){return desktop;}public long uptime(){return now;}
        public boolean schedulerAvailable(){return true;}
        public void localImePolicy(int id){trace.add("ime:"+id);}
        public void focus(int id){trace.add("focus:"+id);}
        public void post(Runnable cb){posts.add(cb);trace.add("post");}
        public void notifyHelper(){trace.add("notify");}
    }
    public static void main(String[] args){
        Fake f=new Fake();InputRoutingService s=new InputRoutingService(new InputRoutingDomain(f));
        f.inputs=Arrays.asList("z","a",null,"a");f.target=false;s.sync();
        check(f.trace.isEmpty()&&s.count()==-1,"no accepted display prohibits input association");
        f.target=true;f.addFails.add("z");s.sync();
        check(s.count()==4&&f.trace.equals(List.of("add:z:owned-display","add:a:owned-display","ime:7","post","notify")),"external count includes null/duplicates while success association tracked once");
        f.trace.clear();f.removeFails.add("a");s.unbind();
        check(f.trace.equals(List.of("remove:a")),"failed adds never become owned; failed remove retained");
        f.trace.clear();s.unbind();check(f.trace.equals(List.of("remove:a")),"pending association restore retried");
        f.removeFails.clear();f.trace.clear();s.unbind();s.unbind();check(f.trace.equals(List.of("remove:a")),"successful restore clears ownership only once");
        f.trace.clear();s.setModeAndSync(0);check(s.mode()==0&&s.count()==4&&f.trace.equals(List.of("notify")),"mode off retains observation but adds/IME none");
        int before=f.visits;s.check();check(f.visits==before,"mode off skips hotplug observation");
        f.trace.clear();for(Runnable cb:f.posts)cb.run();check(f.trace.isEmpty(),"delayed focus denied after mode change");
        f.posts.clear();f.addFails.clear();s.setModeAndSync(1);f.trace.clear();f.inputs=Arrays.asList("a",null,"a","z");s.check();
        check(f.trace.isEmpty(),"device reorder same sorted signature avoids rebind");
        f.inputs=List.of("a","new");s.check();
        check(f.trace.contains("remove:z")&&f.trace.contains("add:new:owned-display")&&s.count()==2,"hotplug descriptor/count change restores then rebinds current devices");
        f.trace.clear();f.desktop=9;for(Runnable cb:f.posts)cb.run();check(f.trace.isEmpty(),"old desktop focus callback not redirected to replacement");
        f.cursor=true;f.now=3999;check(!s.cursorPresent()&&f.mouseQueries==0,"mouse presence initial 4000ms cache");
        f.now=4000;check(s.cursorPresent()&&f.mouseQueries==1,"cursor capability sampled at original interval");
        f.cursor=false;f.now=7999;check(s.cursorPresent()&&f.mouseQueries==1,"mouse cache bounded within original 4000ms");
        f.now=8000;check(!s.cursorPresent()&&f.mouseQueries==2,"cursor observation expiration");
        System.out.println("PASS "+n+" external input routing cases");
    }
}
