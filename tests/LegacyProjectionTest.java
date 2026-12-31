import com.extbridge.daemon.domain.LegacyProjectionDomain;
import com.extbridge.daemon.domain.NativeModeDomain;
import com.extbridge.daemon.model.NativeModeFacts;
import com.extbridge.daemon.repo.LegacyProjectionRepository;
import java.util.*;

public final class LegacyProjectionTest {
    static int checks=0;
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);checks++;System.out.println("PASS "+name);}
    static final class Repo implements LegacyProjectionRepository {
        boolean mirror,desktop,mirrorSurface,side,root,stock,force,attempted,binderAlive=true,geometryUpdated,reassert=true;
        int sideMode,lastAttempt,ext=-1,sideId=-1,pushed=-1;
        final List<String> effects=new ArrayList<>();
        public boolean mirrorMode(){return mirror;}
        public boolean desktopPresent(){return desktop;}
        public boolean mirrorPresent(){return mirrorSurface;}
        public boolean sidePresent(){return side;}
        public boolean rootPresent(){return root;}
        public boolean stockFallback(){return stock;}
        public boolean forceRebuild(){return force;}
        public void clearForceRebuild(){effects.add("clear-force");force=false;}
        public void clearSideAttempt(){effects.add("clear-side");attempted=false;}
        public int sideMode(){return sideMode;}
        public boolean sideAttempted(){return attempted;}
        public int lastSideAttemptMode(){return lastAttempt;}
        public int externalId(){return ext;}
        public int sideId(){return sideId;}
        public int lastPushedId(){return pushed;}
        public void markPushedId(int id){effects.add("pushed="+id);pushed=id;}
        public boolean helperBinderAlive(){return binderAlive;}
        public void cleanup(){effects.add("cleanup");desktop=mirrorSurface=side=root=stock=false;ext=-1;sideId=-1;}
        public void attachMirror(int id){effects.add("attach-mirror="+id);ext=id;root=mirrorSurface=true;if(sideMode>0){side=true;sideId=19;attempted=true;lastAttempt=sideMode;}}
        public void attachDesktop(int id){effects.add("attach-desktop="+id);ext=id;desktop=root=true;}
        public boolean updateMirrorGeometry(){effects.add("geometry");return geometryUpdated;}
        public boolean reassert(){effects.add("reassert");return reassert;}
        public void failAttach(String reason){effects.add(reason);}
        public void rescueSideTasks(int id){effects.add("rescue="+id);}
        public void applySurfaceTransform(){effects.add("transform");}
        public void notifyHelper(){effects.add("notify");}
        public void pushBinder(){effects.add("push");}
        public void checkInput(){effects.add("input");}
        public void enforceRunningTasks(){effects.add("tasks");}
        boolean effects(String...expected){return effects.equals(Arrays.asList(expected));}
        void reset(){effects.clear();}
    }
    static Repo desktop(){Repo r=new Repo();r.desktop=true;r.ext=r.pushed=8;return r;}
    static Repo mirror(){Repo r=new Repo();r.mirror=true;r.mirrorSurface=r.root=true;r.ext=r.pushed=8;return r;}
    public static void main(String[] args){
        Repo d=desktop();LegacyProjectionDomain domain=new LegacyProjectionDomain(d);
        domain.update(8,false,false);
        check(d.effects("reassert","input","tasks"),"T2 stable desktop no rebuild");
        d.reset();domain.update(8,false,true);
        check(d.effects("notify","reassert","input","tasks"),"T2 desktop FPS-only does not transform or rebuild");
        d.reset();domain.update(8,true,false);
        check(d.effects("transform","notify","reassert","input","tasks"),"T2 desktop size transform before input");
        d.reset();d.reassert=false;domain.update(8,false,false);
        check(d.effects("reassert","DESKTOP_REASSERT_REJECTED"),"T2 desktop failed reassert no input/task action");
        d.reset();d.reassert=true;d.force=true;domain.update(8,false,false);
        check(d.effects("clear-force","cleanup","cleanup","attach-desktop=8","pushed=8"),"T2 explicit rebuild preserves legacy order");
        d.reset();domain.update(9,false,false);
        check(d.effects("cleanup","attach-desktop=9","pushed=9"),"T2 new selected desktop attach");
        d.reset();d.mirror=true;domain.update(9,false,false);
        check(d.effects("cleanup","cleanup","attach-mirror=9","pushed=9"),"T2 desktop to mirror cleanup first");
        Repo m=mirror();domain=new LegacyProjectionDomain(m);
        domain.update(8,false,true);
        check(m.effects("geometry","reassert","notify"),"T2 mirror FPS-only updates no attachment");
        m.reset();m.geometryUpdated=true;domain.update(8,false,true);
        check(m.effects("geometry","reassert"),"T2 no duplicate notification for same update");
        m.reset();m.geometryUpdated=false;domain.update(8,true,false);
        check(m.effects("clear-side","cleanup","cleanup","attach-mirror=8","pushed=8"),"T2 physical size changed reconstruct old mirror");
        m.reset();m.sideMode=1;domain.update(8,false,false);
        check(m.effects("cleanup","attach-mirror=8","pushed=8"),"T2 missing requested side retries on new attempt");
        m.reset();domain.update(8,false,false);
        check(m.effects("geometry","reassert","rescue=19"),"T2 stable sidebar uses selected lease rescue");
        m.reset();m.sideMode=0;domain.update(8,false,false);
        check(m.effects("cleanup","attach-mirror=8","pushed=8"),"T2 side off removes inherited sidebar");
        m.reset();m.reassert=false;domain.update(8,false,true);
        check(m.effects("geometry","reassert","MIRROR_REASSERT_REJECTED"),"T2 mirror reassert rejected no followup");
        Repo stock=mirror();stock.stock=true;stock.root=stock.mirrorSurface=false;
        domain=new LegacyProjectionDomain(stock);domain.update(8,false,true);
        check(stock.effects("notify"),"T2 stock mirror no hidden reassert or input");
        stock.reset();stock.mirror=false;domain.update(8,false,false);
        check(stock.effects("clear-side","cleanup","cleanup","attach-desktop=8","pushed=8"),"T2 stock mirror exit cleanup");
        d=desktop();d.pushed=3;d.binderAlive=false;domain=new LegacyProjectionDomain(d);domain.update(8,false,false);
        check(d.effects("reassert","input","tasks","pushed=8","push"),"T2 helper reconnect only selected id publication");
        check(NativeModeDomain.chooseIndex(Arrays.asList(new NativeModeFacts(3840,2160,30f),new NativeModeFacts(3440,1440,60f)))==1,"T2 choose native smooth mode over compatibility 4K30");
        check(NativeModeDomain.chooseIndex(Arrays.asList(null,new NativeModeFacts(320,200,120f),new NativeModeFacts(1920,1080,30f)))==2,"T2 invalid/null candidates and low FPS fallback");
        check(NativeModeDomain.chooseIndex(List.of(new NativeModeFacts(1920,1080,144f),new NativeModeFacts(1920,1080,240f)))==0,"T2 equal area caps FPS score at 120");
        check(NativeModeDomain.chooseIndex(List.of(new NativeModeFacts(1920,1080,60f),new NativeModeFacts(1920,1080,60.1f),new NativeModeFacts(1920,1080,90f)))==2,"T2 original FPS tie epsilon");
        check(NativeModeDomain.chooseIndex(List.of(new NativeModeFacts(320,200,60f)))==-1&&NativeModeDomain.chooseIndex(null)==-1,"T2 no valid reported mode explicit");
        System.out.println("TOTAL PROJECTION "+checks+" checks");
    }
}
