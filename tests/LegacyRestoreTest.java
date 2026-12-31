import com.extbridge.daemon.domain.LegacyRestoreDomain;
import com.extbridge.daemon.repo.LegacyRestoreRepository;
import java.util.*;

public final class LegacyRestoreTest {
    static int checks=0;
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);checks++;System.out.println("PASS "+name);}
    static final class Repo implements LegacyRestoreRepository {
        boolean shutdown,done,unplugged,brightness=true,gestureValid=true,mirror,split=true;
        int ext=8,vd=9;
        final List<String> trace=new ArrayList<>();
        void add(String s){trace.add(s);}
        public boolean shuttingDown(){return shutdown;}
        public boolean cleanupDoneOnShutdown(){return done;}
        public void markCleanupDoneOnShutdown(){done=true;add("shutdown-fence");}
        public void invalidateProjection(){add("invalidate");}
        public void unregisterMirrorListener(){add("listener");}
        public boolean externalUnplugged(){return unplugged;}
        public void clearSideAttempt(){add("side");}
        public boolean brightnessRestorePending(){return brightness;}
        public void restoreBrightness(){add("brightness");}
        public boolean oldGestureTargetValid(){return gestureValid;}
        public void releaseOldGesture(){add("old-gesture");}
        public void clearGestureLocally(){add("local-gesture");}
        public void stopMirrorCursor(){add("cursor");}
        public void unbindInput(){add("input");}
        public int externalId(){return ext;}
        public int desktopId(){return vd;}
        public void unbindWindowManager(boolean unbind,int id){add("wm="+unbind+","+id);}
        public void releaseVirtuals(){add("virtuals");}
        public void releaseQueues(){add("queues");}
        public void releaseSurfaces(){add("surfaces");}
        public void releaseLayers(){add("layers");}
        public void clearProjectionState(){add("clear");ext=vd=-1;}
        public boolean mirrorMode(){return mirror;}
        public boolean splitActive(){return split;}
        public void exitSplitAndRestore(){add("split-restore");}
        public void clearSplitState(){add("split-clear");}
        public void restoreGlobalFullscreen(){add("global");}
        public void resetAppCompat(){add("compat");}
        boolean trace(String... values){return trace.equals(Arrays.asList(values));}
    }
    public static void main(String[] args){
        Repo r=new Repo();
        new LegacyRestoreDomain(r).cleanup(true);
        check(r.trace("invalidate","listener","brightness","old-gesture","cursor","input","wm=true,8","virtuals","queues","surfaces","layers","clear","split-restore","global","compat"),"T2 full restore exact resource order");
        r=new Repo();r.unplugged=true;r.gestureValid=false;
        new LegacyRestoreDomain(r).cleanup(false);
        check(r.trace("invalidate","listener","side","brightness","local-gesture","cursor","input","wm=false,8","virtuals","queues","surfaces","layers","clear","split-restore","global","compat"),"T2 unplug old lease local clear, no redirected gesture");
        r=new Repo();new LegacyRestoreDomain(r).cleanup(false);
        check(r.trace("invalidate","listener","old-gesture","cursor","input","wm=false,8","virtuals","queues","surfaces","layers","clear"),"T2 ordinary desktop rebuild retains global state");
        r=new Repo();r.mirror=true;new LegacyRestoreDomain(r).cleanup(false);
        check(r.trace("invalidate","listener","old-gesture","cursor","input","wm=false,8","virtuals","queues","surfaces","layers","clear","split-restore"),"T2 mirror switch resets split without broad restoration");
        r=new Repo();r.shutdown=true;r.brightness=false;r.vd=-1;
        LegacyRestoreDomain d=new LegacyRestoreDomain(r);d.cleanup(true);
        check(r.trace("shutdown-fence","invalidate","listener","old-gesture","cursor","input","wm=true,8","virtuals","queues","surfaces","layers","clear","split-clear","global","compat"),"T2 shutdown marks once before restore, missing desktop clears split");
        r.trace.clear();d.cleanup(true);check(r.trace.isEmpty(),"T2 duplicate shutdown no effects");
        System.out.println("TOTAL RESTORE "+checks+" checks");
    }
}
