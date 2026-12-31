import com.extbridge.common.model.Screen;
import com.extbridge.daemon.domain.ProjectionRuntimeDomain;
import com.extbridge.daemon.model.*;
import com.extbridge.daemon.repo.ProjectionRuntimeRepository;
import com.extbridge.daemon.service.ProjectionRuntimeService;
import java.util.*;
import java.util.function.Consumer;
public final class ProjectionRuntimePolicyTest{
    static int n;
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);n++;System.out.println("PASS "+name);}
    static final class Fake implements ProjectionRuntimeRepository{
        ProjectionRuntimeDomain d;Screen selection,matchOld;boolean shutdown,helperAlive=true,helperRunning=true,upstream,pending=true,desktop,side,mirror,root,layout=true,resizeReady=true,bbq=true,createDesktop=true,createSide=true,mainMirror=true,reassert=true,selectedValid=true,split,resize=true;
        int width=1280,height=720,physW=1000,physH=600;long now=5000;List<String> trace=new ArrayList<>();PhysicalModeDelta delta=new PhysicalModeDelta(false,false);
        public boolean shuttingDown(){return shutdown;}public long uptime(){return now;}
        public boolean helperAlive(){return helperAlive;}public long lastPushAttempt(){return 0;}public boolean helperRunning(){return helperRunning;}
        public void push(boolean force){trace.add("push:"+force);}public void notifyHelper(){trace.add("notify");}
        public void scheduleHomeSanitize(){trace.add("home");}public boolean retryFailedRelease(){trace.add("retry");return pending;}public boolean upstreamPresent(){return upstream;}
        public void refreshCatalog(){trace.add("refresh");}public Screen selected(){return selection;}
        public boolean matches(int id,long gen){return (selection!=null&&selection.id==id&&selection.generation==gen)||(matchOld!=null&&matchOld.id==id&&matchOld.generation==gen);}
        public void suspendCatalog(){trace.add("suspendCatalog");}
        public int resolvedExternalId(){return d.target()!=null&&!d.suspended()&&selectedValid&&matches(d.target().id,d.target().generation)?d.target().id:-1;}
        public void cleanup(boolean unbind){trace.add("cleanup:"+unbind);d.invalidate();d.clearCreated();d.clearProjectionState();desktop=side=mirror=root=false;}
        public void updateLegacy(int id,boolean size,boolean fps){trace.add("update:"+id+":"+size+":"+fps);}
        public boolean desktopPresent(){return desktop;}public boolean sidePresent(){return side;}public boolean mirrorPresent(){return mirror;}
        public boolean rootPresent(){return root;}public boolean mirrorLayoutReady(){return root&&layout;}public boolean resizeReady(){return resizeReady;}
        public void prepareDesktopConfig(){trace.add("prepareConfig");}
        public int physicalW(){return physW;}public int physicalH(){return physH;}public float physicalFps(){return 60;}
        public int width(){return width;}public int height(){return height;}public int dpi(){return 240;}public float fps(){return 60;}public int rotation(){return 0;}
        public PhysicalModeDelta observeCurrent(){return delta;}public void saveConfig(){trace.add("save");}
        public boolean prepareDesktopSurface(int w,int h,float fps,Consumer<String> mode){trace.add("surface");mode.accept(bbq?"BBQ":"MIRROR");root=true;return bbq;}
        public DesktopAttachment createDesktop(int w,int h,int dpi,float fps,int flags){trace.add("desktop:"+Integer.toHexString(flags));if(!createDesktop)return null;desktop=true;return new DesktopAttachment(42,"vd42");}
        public void desktopMirrorFallback(int id){trace.add("desktopMirror:"+id);}
        public boolean prepareMirrorMain(){trace.add("mirror");if(mainMirror){mirror=root=true;return true;}return false;}
        public void stockMirror(int id){trace.add("stock:"+id);}
        public void prepareSideSurface(int w,int h){trace.add("sideSurface");}
        public SideAttachment createSide(int w,int h,int dpi,float fps){trace.add("side");if(!createSide)return null;side=true;return new SideAttachment(43,7);}
        public boolean sideSurfacePresent(){return true;}public void releaseFailedSide(int id){trace.add("releaseSide:"+id);side=false;}
        public void windowPolicy(int id,boolean enable){trace.add("window:"+id+":"+enable);}
        public void initializeCursor(){trace.add("cursorInit");}public void registerMirrorListener(){trace.add("register");}
        public void unregisterMirrorListener(){trace.add("unregister");}public void startCursor(){trace.add("cursorStart");}public void stopCursor(){trace.add("cursorStop");}
        public int[] display0Size(){return new int[]{800,600};}
        public void mirrorLayout(int pw,int ph,int dw,int dh,int x,int y,int w,int h,float fit,int side,int margin,int left,int top,boolean horiz,boolean vert,boolean single){trace.add("layout:"+x+":"+w+":"+horiz+":"+single);}
        public boolean desktopTransform(int pw,int ph,int w,int h,int rot){trace.add("transform");return true;}
        public boolean canReplace(){return true;}public boolean reassert(int id){trace.add("reassert:"+id);return reassert;}public void unbind(int id){trace.add("unbind:"+id);}
        public boolean oldGestureValid(boolean mir,int drag){return mir&&drag==0||desktop;}
        public boolean resizeDesktop(int id,int w,int h,int dpi,float fps){trace.add("resize:"+id);return resize;}
        public void pointerCenter(float x,float y,boolean mir){trace.add("center:"+mir);}public void pointerLimit(float x,float y){trace.add("limit");}
        public void syncInput(){trace.add("syncInput");}public void launchLauncher(){trace.add("launcher");}
        public boolean splitActive(){return split;}public void splitExitIfActive(){trace.add("exitSplit");split=false;}public void relayoutSplit(){trace.add("relayout");}public void fullscreenLauncher(){trace.add("fullscreenLauncher");}
        public void grantWidget(){trace.add("widget");}public boolean schedulerAvailable(){return true;}public void post(Runnable r,long delay){trace.add("post:"+delay);}
        public void tick(){trace.add("tick");}public void resetOwnedCompat(){trace.add("restoreCompat");}
        public List<Integer> collectTasks(int id){trace.add("collect:"+id);return List.of(6,5);}
        public boolean taskPlatformAvailable(){return true;}public void moveTask(int taskId,int target){trace.add("move:"+taskId+":"+target);}
    }
    private static Screen screen(int id,long generation,int w,int h){return new Screen(id,"fixture","fixture",true,true,2,false,false,w,h,0,160,60f,generation,2,0);}
    public static void main(String[] args){
        Fake f=new Fake();ProjectionRuntimeDomain core=new ProjectionRuntimeDomain(f);f.d=core;ProjectionRuntimeService d=new ProjectionRuntimeService(core);
        f.helperAlive=false;d.beforeTick();check(f.trace.equals(List.of("push:false")),"helper delivery retry runs without selected display");
        f.trace.clear();f.pending=false;d.tickLocked();check(f.trace.equals(List.of("retry")),"pending failed resource release stops before discovering/attaching");
        f.pending=true;f.selection=screen(9,1,1000,600);f.trace.clear();d.tickLocked();
        check(d.target().id==9&&f.trace.equals(List.of("retry","refresh","update:9:false:false")),"only selected logical target enters legacy lifecycle");
        f.trace.clear();d.attachDesktop(99);check(f.trace.isEmpty()&&!d.accepted(),"unselected target cannot create any resource");d.attachDesktop(9);
        check(d.accepted()&&d.extId()==9&&d.desktopId()==42&&"vd42".equals(d.unique())&&d.render().equals("BBQ"),"actual resource and accepted projection owned state");
        check(f.trace.equals(List.of("prepareConfig","surface","desktop:444b","window:42:true","transform","reassert:9","center:false","syncInput","launcher","home","push:true","post:220","notify")),"desktop create -> window policy -> transform/reassert -> input/launcher -> notification exact order");
        long gen=d.generation();check(d.inputAuthorized(gen)&&!d.inputAuthorized(gen+1),"input authorized only by exact accepted selected lease generation");
        f.trace.clear();f.delta=new PhysicalModeDelta(false,true);d.tickLocked();check(f.trace.contains("update:9:false:true"),"FPS-only facts propagated distinctly");
        f.trace.clear();f.split=true;d.liveResize();check(f.trace.equals(List.of("resize:42","transform","post:150","limit","reassert:9","post:300","post:900","post:1850","notify")),"same-aspect resource swap preserves logical display and reflows split in legacy timing order");
        f.trace.clear();f.width=720;f.height=1280;d.liveResize();check(f.trace.equals(List.of("collect:42","tick","move:6:42","move:5:42","notify"))&&d.forceRebuild(),"aspect change requests rebuild and bottom-to-top existing-task migration");
        f.trace.clear();f.selection=screen(9,2,1000,600);d.tickLocked();
        check(f.trace.contains("cleanup:false")&&!d.inputAuthorized(gen)&&d.target().generation==2,"same numeric display ID reused invalidates old lease without WM unbind");
        f.trace.clear();f.bbq=false;d.attachDesktop(9);check(f.trace.contains("desktopMirror:42")&&d.render().equals("MIRROR"),"desktop BLAST unavailable uses original mirror fallback path");
        f.trace.clear();f.reassert=false;f.cleanup(false);d.attachDesktop(9);
        check(d.suspended()&&!d.accepted()&&d.target()==null&&f.trace.contains("cleanup:true")&&f.trace.contains("suspendCatalog"),"failed reassert rejects and suspends rather than rerouting or continuing");
        f.reassert=true;f.trace.clear();d.requestLegacy();d.tickLocked();f.mainMirror=false;d.attachMirror(9);
        check(d.render().equals("NATIVE_MIRROR_STOCK")&&!d.accepted()&&!f.trace.contains("syncInput")&&f.trace.contains("stock:9"),"stock mirror fallback never advertises accepted privileged output");
        f.cleanup(false);d.requestLegacy();d.tickLocked();f.mainMirror=true;f.createSide=false;f.trace.clear();d.attachMirror(9);
        check(d.accepted()&&d.render().equals("MIRROR_COMP")&&d.sideId()==-1&&f.trace.contains("releaseSide:-1")&&f.trace.contains("layout:0:800:true:true"),"side failure releases own side resources and keeps real mirror composite geometry");
        f.cleanup(false);d.requestLegacy();d.tickLocked();f.createSide=true;f.trace.clear();d.attachMirror(9);
        check(d.sideId()==43&&d.render().equals("MIRROR_SIDEBAR")&&f.trace.indexOf("window:43:false")<f.trace.indexOf("cursorInit")&&f.trace.indexOf("reassert:9")<f.trace.indexOf("cursorStart"),"side display owned state and renderer start after accepted reassert");
        f.trace.clear();check(!d.updateMirrorGeometry(true)&&f.trace.isEmpty(),"stable geometry does not redraw or notify");
        f.physW=1200;check(!d.updateMirrorGeometry(true)&&f.trace.isEmpty(),"physical width-only with identical fit leaves geometry no-op (size change handled by tick)");
        f.physH=700;check(d.updateMirrorGeometry(true)&&f.trace.contains("notify"),"changed actual geometry updates shared immutable snapshot");
        f.trace.clear();f.matchOld=f.selection;f.selection=screen(10,3,1200,600);d.tickLocked();
        check(f.trace.contains("cleanup:true")&&d.target().id==10,"still-current old lease can restore WM before selecting a different target");
        f.trace.clear();d.removed(10);check(d.target()==null&&f.trace.equals(List.of("cleanup:false","notify")),"removed selected generation cleans and does not rebind reused ID");
        f.trace.clear();f.upstream=true;d.requestLegacy();d.tickLocked();check(d.suspended()&&f.trace.contains("suspendCatalog")&&!f.trace.contains("refresh"),"upstream name quarantine suspends before discovery");
        System.out.println("PASS "+n+" actual projection lifecycle, lease and resource effect cases");
    }
}
