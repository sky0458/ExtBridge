import com.extbridge.helper.sky0458.domain.*;
import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.repo.LegacyOverlayRepository;
import java.util.*;
public final class LegacyOverlayTest {
    static int checks=0;
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);checks++;System.out.println("PASS "+name);}
    static class Repo implements LegacyOverlayRepository<LegacyStatusRecord,LegacyTaskRecord,LegacySystemRecord,LegacyTelemetryRecord> {
        boolean dead,a11y=true,draw,blackout,observedA11y=true,host;
        int id=5,dpi=240,w=2560,h=1440;
        MirrorSideConfig attached;
        String presets="clock",memo="",theme="night",ratio="1:1";
        final List<String> effects=new ArrayList<>();
        public boolean destroyed(){return dead;}
        public void cache(LegacyStatusRecord s,LegacySystemRecord y,LegacyTelemetryRecord m){effects.add("cache");}
        public void notifyStatus(LegacyStatusRecord s){effects.add("notify");}
        public boolean accessibilityRunning(){return a11y;}
        public boolean canDrawOverlays(){return draw;}
        public boolean blackoutActive(){return blackout;}
        public void disableBlackout(){blackout=false;effects.add("blackout-off");}
        public void detachDesktop(){effects.add("desktop-off");}
        public MirrorSideConfig requestedMirror(LegacyStatusRecord s,boolean a){return new MirrorSideConfig(s.sideVdId,s.physW,s.physH,s.mirX,s.mirY,s.mirW,s.mirH,s.mirrorSideMode,a,1,2,presets,memo,theme,ratio);}
        public MirrorSideConfig attachedMirror(){return attached;}
        public void attachMirror(LegacyStatusRecord s,MirrorSideConfig c){attached=c;effects.add("mirror-attach");}
        public void refreshMirror(LegacyStatusRecord s){effects.add("mirror-refresh");}
        public void syncMirrorEdge(LegacyStatusRecord s){effects.add("mirror-edge");}
        public void detachMirrorEdge(){effects.add("edge-off");}
        public void detachMirror(){attached=null;effects.add("mirror-off");}
        public int attachedDesktopId(){return id;}
        public boolean observedAccessibility(){return observedA11y;}
        public int overlayDpi(){return dpi;}
        public int overlayWidth(){return w;}
        public int overlayHeight(){return h;}
        public void attachDesktop(LegacyStatusRecord s){effects.add("desktop-attach");id=s.vdId;dpi=LegacyOverlayDomain.computeOverlayDpi(s);w=s.virtW;h=s.virtH;}
        public void resizeDesktop(LegacyStatusRecord s){effects.add("desktop-resize");w=s.virtW;h=s.virtH;}
        public boolean inLauncherHost(){return host;}
        public void setLauncherHome(boolean v){effects.add("home="+v);}
        public void refreshDesktopControls(LegacyStatusRecord s,List<LegacyTaskRecord> tasks){effects.add("controls");}
        boolean effects(String... values){return effects.equals(Arrays.asList(values));}
        void clear(){effects.clear();}
    }
    static LegacyTaskRecord task(String pkg,int flags){LegacyTaskRecord row=new LegacyTaskRecord();row.pkg=pkg;row.flags=flags;return row;}
    public static void main(String[] args){
        Repo r=new Repo();
        LegacyOverlayDomain<LegacyStatusRecord,LegacyTaskRecord,LegacySystemRecord,LegacyTelemetryRecord> d=new LegacyOverlayDomain<>(r);
        LegacyStatusRecord st=new LegacyStatusRecord();
        r.blackout=true;d.apply(st,null,null,null);
        check(r.effects("cache","notify","edge-off","mirror-off","blackout-off","desktop-off"),"T4 disconnected removes overlays and blackout");
        r.clear();r.dead=true;d.apply(st,null,null,null);check(r.effects.isEmpty(),"T4 destroyed ignores delayed poll");
        r.dead=false;st.connected=true;st.vdId=5;
        r.clear();d.apply(st,List.of(task("x.a",4)),null,null);
        check(r.effects("cache","notify","edge-off","mirror-off","home=false","controls"),"T4 desktop existing view refresh, no reattach");
        r.clear();st.virtW=2700;d.apply(st,List.of(),null,null);
        check(r.effects("cache","notify","edge-off","mirror-off","desktop-resize","home=true","controls"),"T4 geometry-only desktop resize");
        r.clear();st.virtFps=90;d.apply(st,null,null,null);
        check(r.effects("cache","notify","edge-off","mirror-off","home=false","controls"),"T4 FPS-only desktop no reshape");
        r.clear();st.vdId=6;d.apply(st,null,null,null);
        check(r.effects("cache","notify","edge-off","mirror-off","desktop-attach","home=false","controls"),"T4 different desktop identity reattach");
        r.clear();r.a11y=false;d.apply(st,null,null,null);
        check(r.effects("cache","notify","edge-off","mirror-off"),"T4 no window authority no desktop attach");
        r.clear();r.a11y=true;st.mirrorMode=1;st.sideVdId=9;st.mirW=1920;r.blackout=true;d.apply(st,null,null,null);
        check(r.effects("cache","notify","blackout-off","desktop-off","mirror-attach","mirror-refresh","mirror-edge"),"T4 mirror disables blackout and desktop then sidebar");
        r.clear();st.physFps=120;d.apply(st,null,null,null);
        check(r.effects("cache","notify","desktop-off","mirror-refresh","mirror-edge"),"T4 sidebar FPS-only does not rebuild");
        r.clear();r.memo="new";d.apply(st,null,null,null);
        check(r.effects("cache","notify","desktop-off","mirror-attach","mirror-refresh","mirror-edge"),"T4 changed memo causes original sidebar rebuild");
        r.clear();st.mirX=3;d.apply(st,null,null,null);
        check(r.effects("cache","notify","desktop-off","mirror-attach","mirror-refresh","mirror-edge"),"T4 changed mirror geometry reattach");
        r.clear();st.sideVdId=-1;d.apply(st,null,null,null);
        check(r.effects("cache","notify","desktop-off","edge-off","mirror-off"),"T4 missing side display removes sidebar");
        check(LegacyOverlayDomain.computeOverlayDpi(null)==240,"T4 old default dpi");
        st.virtW=640;st.virtH=480;st.virtDpi=500;check(LegacyOverlayDomain.computeOverlayDpi(st)==107,"T4 old dpi short-edge cap");
        check(LegacyOverlayDomain.launcherTop(List.of(task("com.extbridge.helper.sky0458",4),task("x.a",4)))&&!LegacyOverlayDomain.launcherTop(List.of(task("x.a",4),task("com.extbridge.helper.sky0458",4))),"T4 first top task semantics unchanged");
        usingDockPolicy();
        class Theme implements com.extbridge.helper.sky0458.repo.UiThemePreferences {int value=9;public int get(){return value;}public void set(int next){value=next;}}
        Theme t=new Theme();UiThemeDomain theme=new UiThemeDomain(t);check(theme.get()==2,"T4 legacy theme invalid stored value clamps without rewrite");
        theme.set(-5);check(t.value==0&&theme.get()==0,"T4 theme setting lower clamp");
        theme.set(1);check(t.value==1,"T4 theme setting retains light mode");
        System.out.println("TOTAL OVERLAY "+checks+" checks");
    }
    static void usingDockPolicy(){
        check(DockAutoHideDomain.decide(false,false,false,false,false,false,false,false,true,false,false)==DockAutoHideDomain.Action.CANCEL_AND_SHOW,"T4 fixed dock reveals");
        check(DockAutoHideDomain.decide(true,false,true,false,false,false,false,false,true,false,false)==DockAutoHideDomain.Action.CANCEL_AND_SHOW,"T4 launcher home reveals");
        check(DockAutoHideDomain.decide(true,true,false,true,false,false,false,false,false,false,false)==DockAutoHideDomain.Action.CANCEL,"T4 panel takes priority over IME");
        check(DockAutoHideDomain.decide(true,true,false,false,false,false,false,false,false,false,false)==DockAutoHideDomain.Action.CANCEL_AND_HIDE,"T4 IME immediate hide");
        check(DockAutoHideDomain.decide(true,false,false,false,false,false,false,false,true,false,false)==DockAutoHideDomain.Action.LEAVE,"T4 hidden stable");
        check(DockAutoHideDomain.decide(true,false,false,false,false,false,false,false,false,true,false)==DockAutoHideDomain.Action.LEAVE,"T4 coalesce scheduled hide");
        check(DockAutoHideDomain.decide(true,false,false,false,false,false,false,false,false,true,true)==DockAutoHideDomain.Action.SCHEDULE,"T4 explicit delay resets timer");
    }
}
