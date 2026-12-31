import com.extbridge.daemon.model.*;
import com.extbridge.daemon.repo.*;
import com.extbridge.daemon.domain.*;
import com.extbridge.daemon.service.*;
import java.util.*;
public final class PointerMotionPolicyTest{
    static int count;
    static void check(boolean ok,String n){if(!ok)throw new AssertionError(n);count++;System.out.println("PASS "+n);}
    static final class Effects implements PointerRuntimeRepository{
        long now=1000;boolean valid=true,available=true,visible,helperTop;int mirror=0,side=8,desktop=7;
        PointerGeometry g=new PointerGeometry(800,600,100,0,800,600);
        List<String> trace=new ArrayList<>();List<Integer> target=new ArrayList<>();List<Long> downs=new ArrayList<>();List<float[]> events=new ArrayList<>();
        public boolean validExternal(){return valid;}public boolean injectionAvailable(){return available;}public boolean schedulerAvailable(){return true;}
        public int mirrorMode(){return mirror;}public int mirrorSideMode(){return 1;}public int desktopId(){return desktop;}public int sideId(){return side;}
        public int physicalW(){return 1000;}public int physicalH(){return 600;}public int virtualW(){return 1200;}public int virtualH(){return 700;}
        public PointerGeometry geometry(){return g;}
        public boolean insideMain(float x,float y){return x>=100&&x<900&&y>=0&&y<600;}
        public float[] map(boolean m,int t,float x,float y){return m&&t==0?new float[]{Math.max(0,Math.min(799,x-100)),y}:new float[]{x,y};}
        public long uptime(){return now;}
        public boolean helperTopDisplay0(){return helperTop;}public boolean cursorVisible(){return visible;}
        public void render(float x,float y,boolean pressing,boolean show){trace.add("render:"+pressing+":"+show);visible=show;}
        public void touch(int a,long now,long down,float x,float y,int did){trace.add("T"+a);target.add(did);downs.add(down);events.add(new float[]{x,y});}
        public void mouse(int a,long now,long down,float x,float y,int btn,int ab,float h,float v,int did){trace.add("M"+a+":"+btn+":"+ab);target.add(did);downs.add(down);events.add(new float[]{x,y,h,v});}
        public void post(Runnable cb,long delay){trace.add("post:"+delay);}
        public void sidePostChecks(){trace.add("sideChecks");}public void focus(int d){trace.add("focus:"+d);}
        public void reassertDisplay0(){trace.add("reassert");}public void back(){trace.add("back");}
        public void notifyCapture(boolean enter,float x,float y){trace.add("capture:"+enter);}
        void reset(){trace.clear();target.clear();downs.clear();events.clear();}
    }
    public static void main(String[] args){
        Effects e=new Effects();PointerMotionService d=new PointerMotionService(new PointerMotionDomain(e));
        d.center(10,20);e.valid=false;d.mouse(0,10,20);check(e.trace.isEmpty()&&d.x()==10,"invalid external lease prevents pointer movement/injection");
        e.valid=true;e.available=false;d.mouse(1,0,0);check(e.trace.isEmpty(),"unavailable injection adapter causes no synthetic motion");
        e.available=true;d.mouse(0,-200,10000);check(d.x()==0&&d.y()==699&&e.target.equals(List.of(7))&&e.trace.get(0).equals("M7:0:0"),"desktop relative cursor clamp + explicit desktop target");
        e.reset();d.mouse(1,0,0);check(e.trace.equals(List.of("M7:0:0","M0:1:0","M11:1:1","M12:0:1","M1:0:0","M7:0:0","post:35")),"legacy left click is exact hover/down/press/release/up/hover sequence");
        e.reset();d.mouse(2,0,0);check(e.trace.equals(List.of("back")),"default right click uses legacy Back path");
        e.reset();d.mouse(2,1,0);check(e.trace.get(1).equals("M0:2:0")&&e.trace.get(2).equals("M11:2:2")&&!e.trace.contains("back"),"explicit context click preserves secondary button");
        e.mirror=1;e.now=2000;d.centerMirror(200,100);e.reset();d.mouse(3,0,0);d.mouse(0,-180,0);d.mouse(4,0,0);
        check(e.target.stream().allMatch(t->t==0)&&e.events.get(2)[0]==0&&d.dragDisplay()==-1&&!d.gestureActive(),"mirror drag pinned to display0 across wing boundary, released once without retarget");
        e.reset();d.centerMirror(50,100);d.mouse(1,0,0);
        check(e.trace.equals(List.of("T0","T1","sideChecks","render:false:true"))&&e.target.equals(List.of(8,8)),"side wing click routes touch to exact side display");
        e.reset();e.now=3000;d.sideTouch(0,-50,999);e.now+=12;d.sideTouch(1,120,300);
        check(e.target.equals(List.of(8,8))&&e.downs.equals(List.of(3000L,3000L))&&e.events.get(0)[0]==0&&e.events.get(0)[1]==599,"side direct touch keeps down-time and clamps coordinates");
        e.reset();e.now=4000;d.sideTouch(0,50,20);d.releaseStale();
        check(e.trace.contains("T3")&&e.target.equals(List.of(8,8)),"helper death cancels outstanding side direct touch");
        e=new Effects();e.mirror=1;e.now=10000;d=new PointerMotionService(new PointerMotionDomain(e));
        check(d.hover(2,200)&&d.captured()&&d.x()==90,"physical left edge enters capture into actual wing");
        e.reset();d.capturedMouse(1,0,0,0);check(e.trace.equals(List.of("T0","reassert","render:true:true"))&&e.target.equals(List.of(8)),"captured primary down uses touch plus display0 focus reassert");
        e.reset();check(!d.capturedMouse(0,20,0,0)&&!d.captured()&&e.trace.contains("T1")&&e.target.equals(List.of(8))&&d.x()==110,"crossing back releases held side target without forwarding new gesture to default display");
        e.reset();e.now+=699;check(!d.hover(2,200)&&e.trace.isEmpty(),"700ms cooldown suppresses immediate reentry");
        e.now+=2;check(!d.hover(2,200),"reentry remains fenced until away-from-edge sample");
        d.resetPoll();check(d.pollSample(100,100,e.now,e.g)&&!d.captured(),"initial physical cursor sample is observation only");
        e.now+=20;d.pollSample(120,100,e.now,e.g);e.now+=20;d.pollSample(1,100,e.now,e.g);check(d.captured()&&e.trace.contains("capture:true"),"away-from-edge then eligible physical crossing publishes capture");
        e.reset();d.capturedMouse(6,4,0,0);d.capturedMouse(4,1,0,-3);
        check(e.trace.contains("M11:4:4")&&e.trace.contains("M8:4:0")&&e.events.get(2)[2]==1&&e.events.get(2)[3]==-3,"captured third button and signed axis scroll preserve wire semantics");
        e.reset();check(!d.capturedMouse(5,0,0,0)&&!d.captured()&&e.trace.contains("M12:0:4")&&e.target.stream().allMatch(t->t==8),"capture interrupt releases exact held secondary/middle target and hides cursor");
        e.reset();check(!d.hover(Float.NaN,3)&&e.trace.isEmpty(),"nonfinite hover input refused");
        check(d.stopCapture()==false&&!d.gestureActive(),"capture stop clears held local state without synthetic redirect");
        System.out.println("PASS "+count+" pointer motion/edge capture cases");
    }
}
