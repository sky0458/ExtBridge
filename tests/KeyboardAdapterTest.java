import android.view.*;
import com.extbridge.daemon.repo.manager.*;
import com.extbridge.daemon.domain.*;
import com.extbridge.daemon.repo.*;
import com.extbridge.daemon.model.*;
import java.lang.reflect.Method;
import java.util.*;
public final class KeyboardAdapterTest{
    static int count;
    public static class Manager{
        final List<InputEvent> events=new ArrayList<>();boolean accepted=true;
        public boolean injectInputEvent(InputEvent e,int mode){events.add(e);return accepted;}
    }
    public static class BadSetter extends InputEvent {public void bad(int d){throw new RuntimeException("fixture stamp failed");}}
    static void check(boolean ok,String n){if(!ok)throw new AssertionError(n);count++;System.out.println("PASS "+n);}
    static final class Runtime implements KeyboardRuntimeRepository{
        boolean valid=true,helperTop;int mirror,desktop=7;boolean accepted,stamped=true;List<String> trace=new ArrayList<>();
        public boolean validExternal(){return valid;}public boolean injectionAvailable(){return true;}public int mirrorMode(){return mirror;}public int desktopId(){return desktop;}public boolean helperTopDefault(){return helperTop;}
        public void focus(int id){trace.add("focus:"+id);}
        public InjectionOutcome keyPair(int id,int code,int meta){trace.add("key:"+id+":"+code+":"+meta);return new InjectionOutcome(accepted,stamped);}
        public void ascii(int id,String text){trace.add("ascii:"+id+":"+text);}
        public void backFallback(int id){trace.add("back:"+id);}
    }
    public static void main(String[] args)throws Exception{
        Manager m=new Manager();Method inject=Manager.class.getMethod("injectInputEvent",InputEvent.class,int.class);
        Method[] setter={null};int[] status={0};
        AndroidInputEventRepository repo=new AndroidInputEventRepository(()->m,()->inject,()->setter[0],InputTargetDomain::canAddress,v->status[0]=v);
        AndroidKeyboardEvents k=new AndroidKeyboardEvents(repo);
        InjectionOutcome fail=k.keyPair(7,4,0);check(!fail.accepted&&!fail.stamped&&m.events.isEmpty()&&status[0]==-2,"actual key pair rejects missing non-default stamp before down or up");
        k.ascii(7,"AB");check(m.events.isEmpty(),"actual ASCII sequence rejects unaddressable non-default target without injecting suffix");
        fail=k.keyPair(0,4,0);check(fail.accepted&&fail.stamped&&m.events.size()==2&&m.events.stream().allMatch(e->e.displayId==0),"legal display0 key pair unchanged without setter");
        setter[0]=InputEvent.class.getMethod("setDisplayId",int.class);m.events.clear();
        InjectionOutcome ok=k.keyPair(7,29,2);KeyEvent kd=(KeyEvent)m.events.get(0),ku=(KeyEvent)m.events.get(1);
        check(ok.accepted&&ok.stamped&&m.events.size()==2&&kd.displayId==7&&ku.displayId==7&&kd.action==0&&ku.action==1&&kd.downTime==ku.downTime&&kd.meta==2,"actual keyboard down/up stamps selected display and preserves time/meta");
        m.events.clear();k.ascii(8,"AB");check(m.events.size()==4&&m.events.stream().allMatch(e->e.displayId==8),"actual ASCII events stamped same selected display");
        setter[0]=BadSetter.class.getMethod("bad",int.class);m.events.clear();fail=k.keyPair(7,4,0);
        check(!fail.stamped&&m.events.isEmpty(),"throwing/incompatible setter cannot reach inject fallback or up");
        Runtime r=new Runtime();KeyboardDomain d=new KeyboardDomain(r);
        r.stamped=false;d.key(4,0);check(r.trace.equals(List.of("focus:7","key:7:4:0")),"unaddressable non-default Back never reaches shell fallback");
        r.trace.clear();r.stamped=true;d.key(4,0);check(r.trace.equals(List.of("focus:7","key:7:4:0","back:7")),"legacy explicitly stamped Back failure keeps explicit target fallback");
        r.trace.clear();r.mirror=1;r.helperTop=true;d.key(4,0);check(r.trace.isEmpty(),"helper is top on display0 suppresses legacy Back");
        r.helperTop=false;d.key(4,0);check(r.trace.equals(List.of("key:0:4:0","back:0")),"legal display0 Back fallback unchanged");
        r.trace.clear();r.valid=false;d.ascii("A");d.key(4,0);check(r.trace.isEmpty(),"invalid selected lease blocks key/ASCII entirely");
        System.out.println("PASS "+count+" keyboard adapter and explicit target cases");
    }
}
