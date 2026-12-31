import com.extbridge.helper.sky0458.domain.*;
import com.extbridge.helper.sky0458.service.*;
import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.repo.*;
import java.util.*;
public final class OverlayComponentPolicyTest{
    static void ok(boolean b,String label){if(!b)throw new AssertionError(label);System.out.println("PASS "+label);}
    public static void main(String[] args){
        PomodoroService timer=new PomodoroService();
        ok(!timer.running()&&timer.remain()==1500,"T5 Pomodoro initial 25m paused");
        timer.toggle(1000);ok(timer.running()&&!timer.tick(1999)&&timer.remain()==1500,"T5 elapsed partial second never decrements timer");
        ok(!timer.tick(4200)&&timer.remain()==1497,"T5 elapsed timer catches up multiple seconds without drift");
        timer.toggle(4500);timer.tick(9000);ok(!timer.running()&&timer.remain()==1497,"T5 paused timer does not consume elapsed time");
        timer.toggle(10000);ok(timer.tick(1510000)&&timer.remain()==0&&!timer.running(),"T5 countdown reaches zero once and stops");
        timer.reset(2000000);ok(!timer.running()&&timer.remain()==1500,"T5 reset preserves 25m interval");
        RightClickService right=new RightClickService();
        ok(right.classify(true,true,true,()->{throw new AssertionError();},()->{throw new AssertionError();},true,()->{throw new AssertionError();})==RightClickDecision.DISMISS_POPOVERS,"T5 popovers consume right click before any hit test");
        ok(right.classify(false,true,true,()->true,()->{throw new AssertionError();},true,()->{throw new AssertionError();})==RightClickDecision.CONTEXT_CLICK,"T5 dock task hit first before split/launcher");
        ok(right.classify(false,true,true,()->false,()->true,true,()->{throw new AssertionError();})==RightClickDecision.TOGGLE_SPLIT,"T5 dock split hit toggles local split menu");
        ok(right.classify(false,true,false,()->{throw new AssertionError();},()->{throw new AssertionError();},true,()->true)==RightClickDecision.CONTEXT_CLICK,"T5 current launcher hit only within valid desktop mode");
        ok(right.classify(false,false,true,()->{throw new AssertionError();},()->{throw new AssertionError();},true,()->{throw new AssertionError();})==RightClickDecision.BACK,"T5 disconnected/mirror right click follows old Back fallback");
        List<String> log=new ArrayList<>();
        LocalAudioService audio=new LocalAudioService(new LocalAudioDomain(new LocalAudioRepository(){
            public boolean available(){return true;}public int maximum(){return 0;}public int volume(){return 0;}public boolean muted(){return false;}
            public void adjust(int d){log.add("adjust="+d);}public void setVolume(int v){log.add("volume="+v);}public void mediaKey(int k){log.add("key="+k);}
        }));
        audio.adjust(-1);audio.setVolume(5);audio.mediaKey(85);
        ok(audio.maximum()==1&&audio.volume()==0&&!audio.muted()&&log.equals(List.of("adjust=-1","volume=5","key=85")),"T5 audio maximum safe minimum and actual operation ports");
        PackagePresentationService<String,String> packages=new PackagePresentationService<>(new PackagePresentationDomain<>(new PackagePresentationRepository<String,String>(){
            public String cloneDrawable(String d){return d==null?null:"clone="+d;}
            public String getCachedIcon(String p,String pkg){return "icon="+pkg;}
            public String getCachedLabel(String p,String pkg){return "label="+pkg;}
            public String resolvePkgLabel(String pkg){return "resolve="+pkg;}
        }));
        ok(packages.cloneDrawable("d").equals("clone=d")&&packages.getCachedIcon("pm","p").equals("icon=p")&&packages.getCachedLabel("pm","p").equals("label=p")&&packages.resolvePkgLabel("p").equals("resolve=p"),"T5 package image/label/cache service preserves typed platform ports");
        ok(DockAutoHideService.decide(false,false,false,false,false,false,false,false,true,false,false)==DockAutoHideAction.CANCEL_AND_SHOW,"T5 dock service returns neutral typed legacy decision");
    }
}
