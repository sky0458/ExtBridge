import com.extbridge.helper.sky0458.domain.MirrorSideDomain;
import com.extbridge.helper.sky0458.service.MirrorSideService;
import com.extbridge.helper.sky0458.repo.MirrorSideRepository;
import com.extbridge.helper.sky0458.model.*;
import java.util.*;
public final class MirrorSideTest{
    static void ok(boolean b,String label){if(!b)throw new AssertionError(label);System.out.println("PASS "+label);}
    static final class Repo implements MirrorSideRepository<String>{
        List<String> calls=new ArrayList<>();int mode=1;
        public MirrorSideTheme theme(String c){return new MirrorSideTheme("night",0xff123456);}
        public int sideMode(){return mode;}
        public void setSideMode(int n){calls.add("side="+n);}
        public void setMirrorMode(int n){calls.add("mirror="+n);}
        public void refresh(String c){calls.add("refresh");}
        public void touch(int act,float x,float y){calls.add(act+":"+x+","+y);}
    }
    static final class Source implements MirrorWingSource<String>{
        MirrorWingState state;
        List<String> calls=new ArrayList<>();
        public MirrorWingState state(){return state;}
        public boolean draw(String c,boolean right,int w,int h,int dw,int dh){calls.add(right+":"+w+","+h+"->"+dw+","+dh);return true;}
    }
    static MirrorWingState state(boolean right,int vd){return new MirrorWingState(
        new MirrorWingState.Wing(true,10,20,100,200),new MirrorWingState.Wing(right,300,20,right?150:0,200),800,600,vd,2);}
    public static void main(String[] args){
        Repo repo=new Repo();MirrorSideService<String,String> s=new MirrorSideService<>(new MirrorSideDomain<>(repo));Source src=new Source();
        ok(s.meta(0)==null&&!s.render("canvas",100,100,0),"T5 no live mirror source offers no metadata/render");
        src.state=state(true,-1);s.publish(src);ok(s.meta(0)==null,"T5 invalid attached display does not advertise wing");
        src.state=state(true,5);
        ok(Arrays.equals(s.meta(1),new int[]{300,20,150,200,800,600,5,1,2}),"T5 dual right wing geometry retains exact legacy metadata");
        ok(s.render("canvas",80,120,1)&&src.calls.equals(List.of("true:150,200->80,120")),"T5 render chooses right live source and exact source/dest dimensions");
        src.state=state(false,5);
        ok(Arrays.equals(s.meta(1),new int[]{10,20,100,200,800,600,5,0,2})&&s.render("canvas",80,120,1)&&src.calls.get(1).startsWith("false:"),"T5 absent right wing uses left exactly as legacy");
        ok(!s.render(null,80,120,0)&&!s.render("canvas",0,120,0),"T5 invalid canvas/destination never draw");
        int[] meta=s.meta(0);
        ok(Arrays.equals(s.mapTouch(meta,50,100,100,200),new float[]{60,120})&&Arrays.equals(s.mapTouch(meta,-5,500,100,200),new float[]{10,220}),"T5 scaled touch and clamp preserve wing coordinates");
        ok(s.mapTouch(meta,0,0,0,200)==null,"T5 zero-width touch surface is rejected");
        ok(Arrays.equals(s.fit(400,400,100,200,80,340,300,false),new int[]{200,400})&&Arrays.equals(s.fit(400,400,100,200,80,340,300,true),new int[]{310,400}),"T5 portrait fit and existing wide-touch boost");
        ok(Arrays.equals(s.fit(400,400,200,100,80,340,300,true),new int[]{400,270}),"T5 landscape fit and existing tall-touch boost");
        s.align("app");repo.mode=2;s.align("app");s.dex("app");s.touch(1,10,20);
        ok(repo.calls.equals(List.of("side=2","refresh","side=1","refresh","mirror=0","refresh","1:10.0,20.0")),"T5 side alignment/DeX and touch command order");
        ok(s.theme("app").id.equals("night")&&s.theme("app").color==0xff123456,"T5 theme uses persisted typed values");
        s.publish(null);ok(s.meta(0)==null&&!s.render("canvas",100,100,0),"T5 removed live source cannot render historical wing");
    }
}
