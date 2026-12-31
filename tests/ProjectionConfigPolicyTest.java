import com.extbridge.daemon.domain.*;
import com.extbridge.daemon.model.*;
import com.extbridge.daemon.repo.*;
import com.extbridge.daemon.service.*;
import java.util.*;
public final class ProjectionConfigPolicyTest{
    static int n;
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);n++;System.out.println("PASS "+name);}
    static final class Fake implements ProjectionConfigRepository{
        int selected=9,active=9,mirror,fullscreen=1,side=1;boolean request=true,follow=true;
        NativeModeFacts current=new NativeModeFacts(2560,1440,60);
        ProjectionConfigRecord stored;
        List<String> trace=new ArrayList<>();List<ReportedMode> modes=new ArrayList<>();List<Runnable> delayed=new ArrayList<>();
        final class Mode implements ReportedMode{
            final int id,w,h;final float f;
            Mode(int id,int w,int h,float f){this.id=id;this.w=w;this.h=h;this.f=f;}
            public int id(){return id;}public int width(){return w;}public int height(){return h;}public float fps(){return f;}
            public boolean request(){trace.add("request:"+id);if(request&&follow)current=new NativeModeFacts(w,h,f);return request;}
        }
        public ProjectionConfigRecord load(ProjectionConfigRecord d){return stored;}
        public void save(ProjectionConfigRecord d){stored=d;trace.add("save");}
        public int fullscreenPolicy(){return fullscreen;}public int sideMode(){return side;}public void loadPolicy(int fs,int sm){fullscreen=fs;side=sm;}
        public List<ReportedMode> reportedModes(){return modes;}
        public NativeModeFacts currentMode(){return current;}
        public int selectedId(){return selected;}public int activeId(){return active;}public int mirrorMode(){return mirror;}public boolean schedulerAvailable(){return true;}
        public void sleep(long ms){trace.add("sleep:"+ms);}
        public void post(Runnable r,long delay){trace.add("post:"+delay);delayed.add(r);}
        public void resizeOrRebuild(){trace.add("resize");}public void requestMirrorRebuild(){trace.add("rebuild");}
        public void transform(){trace.add("transform");}public void reassert(){trace.add("reassert");}public void notifyHelper(){trace.add("notify");}
    }
    public static void main(String[] args){
        Fake f=new Fake();ProjectionConfigService s=new ProjectionConfigService(new ProjectionConfigDomain(f));
        check(!s.load()&&!s.explicit()&&s.virtualWidth()==2560,"missing persisted config leaves defaults");
        f.modes=List.of(f.new Mode(1,3840,2160,30),f.new Mode(2,3440,1440,60));
        s.prepareDesktop();
        check(s.physicalWidth()==3440&&s.virtualWidth()==3440&&f.trace.equals(List.of("request:2","sleep:120")),"automatic native preference selects >=49.5Hz reported mode, not higher slow panel timing");
        f.trace.clear();check(!s.apply(10,10,20,6000,0,-1)&&f.trace.isEmpty(),"invalid dimensions/DPI fail before persistence or mode mutation");
        f.modes=List.of(f.new Mode(3,1920,1080,59),f.new Mode(4,3440,1440,60),f.new Mode(5,1920,1080,90));
        f.trace.clear();check(s.apply(1920,1080,240,6000,0,0)&&s.lastPhysicalResult()==1&&s.explicit()&&f.trace.equals(List.of("save","request:3","sleep:120","post:250","post:700","resize")),"resolution match outranks FPS difference; save before physical request and resize");
        f.trace.clear();check(s.apply(1920,1080,240,0,5,-1)&&s.lastPhysicalResult()==1&&f.trace.contains("request:5"),"exact explicit reported mode id overrides FPS scoring");
        f.trace.clear();check(s.apply(1920,1080,240,12345,0,-1)&&s.lastPhysicalResult()==-1&&f.trace.equals(List.of("save","resize")),"no EDID mode within tolerance keeps virtual config and reports unsupported");
        f.request=false;f.trace.clear();check(s.apply(1920,1080,240,6000,3,-1)&&s.lastPhysicalResult()==-2&&f.trace.equals(List.of("save","request:3","resize")),"physical invocation failure distinct from virtual apply");
        f.request=true;f.follow=false;f.trace.clear();check(s.apply(1920,1080,240,6000,3,-1)&&s.lastPhysicalResult()==-3&&f.trace.contains("post:700"),"accepted command but mismatched observed physical mode reports system locked");
        f.trace.clear();check(s.rotate(1)==1&&s.virtualWidth()==1080&&s.virtualHeight()==1920&&f.trace.equals(List.of("save","resize")),"portrait rotation stores explicit swapped dimensions");
        f.trace.clear();s.prepareDesktop();check(f.trace.isEmpty()&&s.virtualWidth()==1080,"explicit stored settings disable automatic physical override");
        f.current=new NativeModeFacts(1920,1080,92);s.observeCurrent();f.trace.clear();f.current=new NativeModeFacts(1920,1080,95);f.mirror=1;s.syncPhysical();
        check(f.trace.equals(List.of("reassert","notify"))&&s.physicalFps()==95,"FPS-only observation does not rebuild or regenerate geometry");
        f.trace.clear();f.current=new NativeModeFacts(2560,1440,95);s.syncPhysical();check(f.trace.equals(List.of("rebuild")),"mirror dimension observation rebuilds");
        f.trace.clear();f.mirror=0;f.current=new NativeModeFacts(3440,1440,60);s.syncPhysical();check(f.trace.equals(List.of("transform","reassert","notify")),"desktop size observation transforms then reasserts");
        f.trace.clear();f.selected=10;s.syncPhysical();check(f.trace.isEmpty(),"replacement target observation ignored by active physical callback");
        f.stored=new ProjectionConfigRecord(1280,720,180,50,0,2,3,true);check(s.load()&&s.virtualWidth()==1280&&s.rotation()==2&&f.fullscreen==0&&f.side==3,"old persisted policy/config restored through typed record");
        System.out.println("PASS "+n+" projection config and observed physical-mode cases");
    }
}
