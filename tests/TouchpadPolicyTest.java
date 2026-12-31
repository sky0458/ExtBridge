import com.extbridge.helper.sky0458.domain.*;
import com.extbridge.helper.sky0458.service.*;
import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.repo.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
public final class TouchpadPolicyTest{
    static void ok(boolean b,String label){if(!b)throw new AssertionError(label);System.out.println("PASS "+label);}
    static TouchpadGestureResult event(TouchpadGestureService s,int a,int count,long t,float x,float y,float x2,float y2,boolean locked){
        return s.event(a,count,t,x,y,x2,y2,600,2f,2560,1.6f,locked);
    }
    static boolean command(TouchpadGestureResult r,int type){return r.commands.size()==1&&r.commands.get(0).type==type;}
    static final class Repo implements TouchpadRepository<String>,TouchpadRepository.Backend<String>{
        final List<Integer> mouse=Collections.synchronizedList(new ArrayList<>());
        CountDownLatch down=new CountDownLatch(1),allowDown=new CountDownLatch(1);
        boolean block;
        public Backend<String> backend(){return this;}
        public void copyText(String c,String t){}
        public int theme(String c){return 1;}public void start(String c){}public void refresh(String c){}
        public boolean binderConnected(){return true;}public void requestBinder(String c){}
        public void onBinder(Runnable r){}public void removeBinder(Runnable r){}
        public LegacyStatusRecord status(){return new LegacyStatusRecord();}
        public int[] mouse(int t,float a,float b){
            mouse.add(t);if(block&&t==3){down.countDown();try{allowDown.await(2,TimeUnit.SECONDS);}catch(InterruptedException ex){Thread.currentThread().interrupt();}}
            return new int[]{1,2};
        }
        public void key(int c,int m){}public void ascii(String t){}public void paste(boolean c){}
        public int toggleInput(){return 1;}public void back(){}public void home(){}
        public void moveCursor(float x,float y,boolean p){}public int rightClick(int x,int y){return 2;}
        public boolean blackoutActive(){return false;}public void toggleBlackout(String ctx){}
    }
    public static void main(String[] args)throws Exception{
        TouchpadGestureService g=new TouchpadGestureService();
        event(g,0,1,1000,100,100,0,0,false);
        ok(command(event(g,1,1,1100,100,100,0,0,false),1),"T5 touchpad short one-finger tap emits legacy click");
        ok(command(event(g,0,1,1200,100,100,0,0,false),3),"T5 double tap within 240ms enters primary drag");
        TouchpadGestureResult move=event(g,2,1,1220,110,105,0,0,false);
        float dist=(float)Math.hypot(10f,5f);
        float gain=1.6f*1f*2.1f*(1f+Math.min(dist,36f)*(.045f/2f));
        ok(command(move,0)&&Math.abs(move.commands.get(0).a-10f*gain)<1e-5f&&Math.abs(move.commands.get(0).b-5f*gain)<1e-5f,"T5 touchpad retains original density/speed/portrait acceleration");
        ok(command(event(g,1,1,1240,110,105,0,0,false),4),"T5 double tap drag releases primary on UP");
        event(g,0,1,2000,100,100,0,0,true);TouchpadGestureResult locked=event(g,1,1,2100,100,100,0,0,true);
        ok(locked.clearDragLock&&command(locked,4),"T5 locked drag short tap clears drag and releases");
        event(g,0,1,3000,100,100,0,0,false);event(g,5,2,3010,100,100,120,100,false);
        ok(event(g,6,2,3120,100,100,120,100,false).rightClick,"T5 two-finger short tap routes contextual right click");
        event(g,0,1,4000,100,100,0,0,false);event(g,5,2,4010,100,100,120,100,false);
        TouchpadGestureResult scroll=event(g,2,2,4030,120,116,140,116,false);
        ok(command(scroll,5)&&scroll.commands.get(0).a==-.5f&&scroll.commands.get(0).b==.5f&&!event(g,6,2,4100,120,116,140,116,false).rightClick,"T5 two-finger scroll axes/sign and no subsequent tap");
        event(g,0,1,5000,580,100,0,0,false);TouchpadGestureResult rail=event(g,2,1,5010,580,116,0,0,false);
        ok(command(rail,5)&&rail.commands.get(0).a==0f&&rail.commands.get(0).b==.5f,"T5 right rail vertical scroll threshold");
        event(g,0,1,6000,100,100,0,0,false);event(g,1,1,6100,100,100,0,0,false);event(g,0,1,6200,100,100,0,0,false);
        ok(command(event(g,3,1,6240,100,100,0,0,false),4),"T5 cancel during primary drag releases");
        g.reset();ok(!event(g,99,1,7000,0,0,0,0,false).handled,"T5 unsupported MotionEvent stays with framework");
        Repo r=new Repo();TouchpadService<String> service=new TouchpadService<>(new TouchpadDomain<>(r));
        ok(service.textKind("")==TouchpadTextKind.ENTER&&service.textKind("Hello 42!") == TouchpadTextKind.ASCII&&service.textKind("你好")==TouchpadTextKind.CLIPBOARD&&service.textKind("a\n")==TouchpadTextKind.CLIPBOARD,"T5 input text enter/ASCII/clipboard distinction");
        ExecutorService io=Executors.newSingleThreadExecutor();
        AtomicBoolean destroyed=new AtomicBoolean();List<Integer> reports=Collections.synchronizedList(new ArrayList<>());
        TouchpadInputSession<String> session=service.inputSession(io,destroyed::get,(type,xy)->reports.add(type));
        r.block=true;
        try{
            session.send(3,0,0);ok(r.down.await(2,TimeUnit.SECONDS),"T5 active primary command accepted by actual FIFO worker");
            session.releaseHeld(false,()->{});destroyed.set(true);r.allowDown.countDown();io.submit(()->{}).get(2,TimeUnit.SECONDS);
            ok(r.mouse.equals(List.of(3,4)),"T5 teardown release remains FIFO after primary DOWN even destroyed");
            session.releaseHeld(false,()->{throw new AssertionError("already released");});
            io.submit(()->{}).get(2,TimeUnit.SECONDS);ok(r.mouse.equals(List.of(3,4)),"T5 repeated release does not add spurious mouse up");
        }finally{r.allowDown.countDown();io.shutdownNow();}
        List<String> runtimeLog=new ArrayList<>();
        BridgeRuntimeService<String> runtime=new BridgeRuntimeService<>(new BridgeRuntimeDomain<>(new BridgeRuntimeRepository<String>(){
            public void start(String c){runtimeLog.add("start");}public void toggleRemoteBlackout(){runtimeLog.add("remote");}
        }));
        runtime.toggleBlackout("app");ok(runtimeLog.equals(List.of("start","remote")),"T5 absent overlay starts then uses legacy remote blackout fallback");
        runtimeLog.clear();runtime.publish("app",new BridgeRuntimeHooks(){
            public boolean destroyed(){return false;}public void refresh(){runtimeLog.add("refresh");}public void edgeCapture(boolean v){}
            public boolean toggleBlackout(){runtimeLog.add("local");return true;}public boolean blackoutActive(){return true;}
            public int rightClickTarget(int x,int y){return 2;}public void moveCursor(float x,float y,boolean p){runtimeLog.add("cursor");}
        });
        runtime.toggleBlackout("app");runtime.moveCursor(1,2,false);
        ok(runtime.blackoutActive()&&runtime.rightClickTarget(1,2)==2&&runtimeLog.equals(List.of("refresh","local","cursor")),"T5 live overlay port handles blackout/rightclick/cursor without remote fallback");
    }
}
