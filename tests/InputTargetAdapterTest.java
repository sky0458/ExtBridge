import com.extbridge.daemon.domain.InputTargetDomain;
import com.extbridge.daemon.repo.manager.AndroidInputEventRepository;
import android.view.InputEvent;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
public final class InputTargetAdapterTest {
    static int count=0;
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);count++;System.out.println("PASS "+name);}
    public static class Manager {
        public int calls,lastTarget,lastMode;
        boolean rejectMode;
        public boolean injectInputEvent(InputEvent e,int mode){calls++;lastTarget=e.displayId;lastMode=mode;if(rejectMode&&mode!=0)throw new IllegalArgumentException("legacy mode");return true;}
    }
    public static class ThrowStamp extends InputEvent {public void setDisplayId(int target){throw new SecurityException("fixture denied");}}
    public static void main(String[] args)throws Exception{
        Method inject=Manager.class.getMethod("injectInputEvent",InputEvent.class,int.class);
        Method stamp=InputEvent.class.getMethod("setDisplayId",int.class);
        AtomicReference<Method> setter=new AtomicReference<>(null);
        Manager manager=new Manager();AtomicInteger status=new AtomicInteger();
        AndroidInputEventRepository repo=new AndroidInputEventRepository(()->manager,()->inject,setter::get,InputTargetDomain::canAddress,status::set);
        check(!repo.invokeInjectInputMode(new InputEvent(),9,0)&&manager.calls==0&&status.get()==-2,"T5 input non-default target without display stamp fails closed, no default-screen invocation");
        check(repo.invokeInjectInputMode(new InputEvent(),0,0)&&manager.calls==1&&manager.lastTarget==0,"T5 input legitimate default target old behavior unchanged");
        setter.set(stamp);check(repo.invokeInjectInputMode(new InputEvent(),9,0)&&manager.calls==2&&manager.lastTarget==9,"T5 input exact selected target stamped before call");
        int before=manager.calls;check(!repo.invokeInjectInputMode(new ThrowStamp(),9,2)&&manager.calls==before&&status.get()==-1,"T5 failed stamp or mode fallback never injects unmarked event");
        manager.rejectMode=true;check(repo.invokeInjectInputMode(new InputEvent(),7,2)&&manager.lastTarget==7&&manager.lastMode==0,"T5 legacy fallback retains exact explicit stamped target");
        check(!InputTargetDomain.canAddress(-1,true)&&!repo.invokeInjectInputMode(new InputEvent(),-1,0),"T5 invalid target denied");
        System.out.println("TOTAL INPUT TARGET ADAPTER "+count+" checks");
    }
}
