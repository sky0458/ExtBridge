import com.extbridge.common.model.Screen;
import com.extbridge.common.domain.*;
import com.extbridge.common.repo.manager.OwnedDisplays;
import com.extbridge.common.service.DisplaySessionService;
import com.extbridge.helper.sky0458.domain.OutputDomain;
import com.extbridge.helper.sky0458.model.DisplayChoices.*;
import com.extbridge.helper.sky0458.repo.DisplayControlRepository;
import com.extbridge.helper.sky0458.service.OutputService;
import java.util.*;

public final class DisplayPolicyTest {
    private static int checks;
    private static void check(boolean value,String test) {if(!value)throw new AssertionError(test);checks++;System.out.println("PASS "+test);}
    private static Screen s(int id,int type,boolean pres,boolean owned,boolean quarantine,boolean valid,String identity,float hz,int rot) {
        return new Screen(id,"screen "+id,identity,valid,pres,type,owned,quarantine,1920,1080,rot,160,hz,0);
    }
    private static Screen external(int id){return s(id,2,true,false,false,true,"physical"+id,60,0);}
    private static Screen virtual(int id){return s(id,5,true,false,false,true,"thirdparty"+id,60,0);}
    private static final class FakeRemote implements DisplayControlRepository {
        Snapshot state=Snapshot.unavailable(Snapshot.Transport.OFFLINE);
        int selectCalls,suspendCalls;
        public Snapshot snapshot(){return state;}
        public boolean selectLegacy(long e,int id,long g){selectCalls++;return true;}
        public boolean suspendLegacy(long e){suspendCalls++;return true;}
    }
    public static void main(String[] args) {
        List<Screen> raw=new ArrayList<>();
        DisplayCatalog catalog=new DisplayCatalog(()->new ArrayList<>(raw));
        DisplaySessionService service=new DisplaySessionService(catalog);
        raw.add(s(0,2,true,false,false,true,"primary",60,0));
        raw.add(s(3,5,false,false,false,true,"not presentation",60,0));
        raw.add(s(4,5,true,true,false,true,"own VD",60,0));
        raw.add(s(5,5,true,false,true,true,"quarantine",60,0));
        raw.add(s(6,2,true,false,false,false,"removed",60,0));
        raw.add(virtual(7));
        List<Screen> list=service.refresh();
        check(list.size()==1&&list.get(0).id==7,"F02 candidate: excludes default/non-category/own/quarantined/invalid, accepts third-party virtual presentation");
        check(service.legacyTarget()==null,"F02 virtual not legacy-capable");
        check(!service.selectLegacy(7,list.get(0).generation),"F02 reject virtual privileged selection");
        raw.clear();raw.add(external(8));list=service.refresh();
        Screen old=service.legacyTarget();
        check(old!=null&&old.id==8,"F03 legacy single auto attach");
        raw.add(virtual(9));service.refresh();
        check(service.legacyTarget().id==8,"F03 no silent switch when second appears");
        raw.remove(0);service.removed(8);service.refresh();
        check(service.legacyTarget()==null,"F03 selected unplug no fallback");
        raw.add(external(8));list=service.refresh();
        Screen replug=list.stream().filter(x->x.id==8).findFirst().get();
        check(replug.generation!=old.generation,"F03 ID reuse generation increments");
        check(!service.selectLegacy(8,old.generation),"F03 stale generation rejected");
        check(service.selectLegacy(8,replug.generation),"F03 explicit valid legacy selected");
        raw.set(raw.size()-1,s(8,2,true,false,false,true,"physical8",120,0));
        service.refresh();Screen fps=service.legacyTarget();
        check(fps.generation==replug.generation&&fps.sameGeometry(replug)&&fps.refreshHz==120,"D14 FPS only preserves geometry/generation");
        raw.set(raw.size()-1,s(8,2,true,false,false,true,"physical8",120,1));
        service.refresh();Screen rotate=service.legacyTarget();
        check(!rotate.sameGeometry(fps)&&rotate.generation==fps.generation,"D14 rotation changes geometry not ownership");
        raw.set(raw.size()-1,new Screen(8,"screen 8","physical8",true,true,2,false,false,1920,1080,1,160,120,0,1,0));
        check(service.refresh().size()==2&&service.legacyTarget()==null,"D15 OFF candidate visible, legacy input/output suspended");
        raw.set(raw.size()-1,new Screen(8,"screen 8","physical8",true,true,2,false,false,1920,1080,1,160,120,0,2,0));
        service.refresh();check(service.legacyTarget().generation==rotate.generation,"D15 ON same instance resumes only original selection");
        raw.set(raw.size()-1,s(8,2,true,false,false,true,"different hardware",120,1));
        service.refresh();check(service.legacyTarget()==null,"F03 identity changed stale selection invalidated");
        service.suspend();check(service.legacyTarget()==null,"F03 suspension sticky");
        DisplayCatalog multi=new DisplayCatalog(()->Arrays.asList(external(18),external(19)));
        multi.refresh();check(multi.legacyTarget()==null,"F03 initial two physical candidates require choice");
        OwnedDisplays owned=new OwnedDisplays();
        owned.begin();check(owned.pending(),"F02 pending create quarantine");
        owned.finish(20);check(!owned.pending()&&owned.contains(20),"F02 synchronous ownership registration");
        check(owned.ids().length==1&&owned.ids()[0]==20,"F02 owned wire snapshot");
        owned.removed(20);check(owned.contains(20),"F02 stale remove cannot clear live owned id");
        owned.retiring(20);owned.released(20);check(owned.contains(20),"F02 release quarantines pending callback");
        owned.removed(20);check(!owned.contains(20),"F02 confirmed removal releases retired id");
        owned.begin();owned.finish(22);owned.retiring(22);owned.released(22);
        owned.reconcileVisible(Collections.emptySet());check(!owned.contains(22),"F02 completed absence watchdog clears retired id");
        owned.begin();owned.finish(-1);check(!owned.pending()&&owned.ids().length==0,"F02 failed creation no leaked pending");
        MirrorGeometry left=MirrorGeometry.fit(3440,1440,1920,1200,1,48);
        MirrorGeometry right=MirrorGeometry.fit(3440,1440,1920,1200,2,48);
        MirrorGeometry centered=MirrorGeometry.fit(3440,1440,1920,1200,3,48);
        check(left.mirX==0&&right.mirX==1136&&centered.mirX==568,"F06 old side mode numeric semantics");
        check(left.inside(0,0)&&!left.inside(left.mirW,0),"F06 mirror exclusive edge");
        check(right.mapX(0,right.mirX,3440)==0&&right.mapX(0,3440,3440)==1919,"F07 map right side origin and clamp");
        check(right.mapX(24,2000,3440)==2000,"F07 side coordinate not double transformed");
        MirrorGeometry vertical=MirrorGeometry.fit(1080,2400,1920,1080,2,48);
        check(vertical.mirY>0&&vertical.mirX==0,"F06 vertical mode alignment");
        check(DisplaySettings.validDims(640,480)&&!DisplaySettings.validDims(639,479),"F05 dims bounds");
        check(DisplaySettings.normalizeRotation(-1)==3&&DisplaySettings.normalizeRotation(4)==0,"F05 rotation normalizes");
        check(DisplaySettings.clampFps(Float.NaN,60)==60&&DisplaySettings.clampFps(500,60)==360,"F05 FPS bounds");
        check(DisplaySettings.splitRatio(.1f)==.25f&&DisplaySettings.splitRatio(.9f)==.75f,"F08 split ratio bounds");
        check(Arrays.equals(DisplaySettings.splitRect(1000,600,10,0,.5f),new int[]{0,0,495,600}),"F08 split horizontal");
        check(Arrays.equals(DisplaySettings.splitRect(600,1000,10,1,.5f),new int[]{0,505,600,1000}),"F08 split vertical");
        FakeRemote remote=new FakeRemote();
        List<Screen> local=new ArrayList<>(List.of(virtual(30)));
        OutputService helper=new OutputService(new DisplayCatalog(()->new ArrayList<>(local)),new OutputDomain(remote));
        OutputService.State offline=helper.refresh();Choice candidate=offline.choices.get(0);
        check(candidate.basicAllowed&&!candidate.legacyAllowed(),"F04 offline basic allowed, no legacy claim");
        check(helper.prepareBasic(candidate)&&remote.suspendCalls==0,"F04 no daemon public path");
        remote.state=Snapshot.unavailable(Snapshot.Transport.UNSUPPORTED);
        check(!helper.refresh().choices.get(0).basicAllowed&&!helper.prepareBasic(candidate),"F04 incompatible daemon blocks unsafe basic");
        remote.state=new Snapshot(Snapshot.Transport.READY,44,-1,true,Set.of(30),List.of());
        check(helper.refresh().choices.isEmpty(),"F02 helper excludes authenticated daemon owned id");
        remote.state=new Snapshot(Snapshot.Transport.READY,44,8,false,Set.of(),List.of(new RemoteDisplay(8,12,true,true)));
        OutputService.State ready=helper.refresh();
        Choice basic=ready.choices.stream().filter(c->c.local!=null).findFirst().get();
        Choice legacy=ready.choices.stream().filter(Choice::legacyAllowed).findFirst().get();
        check(legacy.local==null&&helper.selectLegacy(legacy)&&remote.selectCalls==1,"F03 daemon-only legacy explicitly selectable");
        check(helper.prepareBasic(basic)&&remote.suspendCalls==1,"F04 suspend handshake before basic show");
        check(!helper.stillValid(basic.local,basic.epoch,ready),"F04 active legacy disallows basic window");
        remote.state=new Snapshot(Snapshot.Transport.READY,44,-1,true,Set.of(),List.of());
        check(helper.stillValid(basic.local,basic.epoch,helper.refresh()),"F04 suspended legacy permits window");
        local.set(0,new Screen(30,"screen 30","thirdparty30",true,true,5,false,false,1920,1080,0,160,120,0));
        Screen current=helper.currentScreen(basic.local,basic.epoch,helper.refresh());
        check(current!=null&&current.generation==basic.local.generation&&current.refreshHz==120&&current.sameGeometry(basic.local),"D14 attached basic metrics refresh returns same-generation FPS snapshot");
        local.set(0,new Screen(30,"screen 30","thirdparty30",true,true,5,false,false,1280,720,1,180,120,0));
        current=helper.currentScreen(basic.local,basic.epoch,helper.refresh());
        check(current!=null&&current.generation==basic.local.generation&&!current.sameGeometry(basic.local),"D14 resize/rotate/density update same window lease");
        remote.state=new Snapshot(Snapshot.Transport.READY,45,-1,true,Set.of(),List.of());
        check(!helper.prepareBasic(basic)&&!helper.selectLegacy(legacy),"F10 reject stale remote epoch");
        helper.removed(30);check(!helper.prepareBasic(basic),"F03 stale local ID rejected after remove");
        System.out.println("TOTAL "+checks+" checks");
    }
}
