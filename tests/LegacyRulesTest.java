import com.extbridge.daemon.domain.SettingsDomain;
import com.extbridge.daemon.domain.BrightnessDomain;
import com.extbridge.daemon.domain.InputAssociationLease;
import com.extbridge.daemon.domain.DisplayLeaseDomain;
import com.extbridge.daemon.domain.TaskListDomain;
import com.extbridge.daemon.repo.TaskListRepository;
import com.extbridge.daemon.service.TaskListService;
import com.extbridge.daemon.model.TaskFacts;
import com.extbridge.helper.sky0458.domain.MirrorPreferencesDomain;
import com.extbridge.helper.sky0458.repo.MirrorPreferencesRepository;
import com.extbridge.helper.sky0458.service.MirrorPreferencesService;
import com.extbridge.daemon.repo.LegacyOutputRepository;
import com.extbridge.daemon.service.DisplayControlService;
import com.extbridge.common.domain.DisplayCatalog;
import com.extbridge.common.model.Screen;
import com.extbridge.daemon.model.BrightnessRecord;
import com.extbridge.daemon.repo.database.BrightnessBackupFile;
import com.extbridge.daemon.service.BrightnessService;
import com.extbridge.daemon.repo.database.FileSettingsRepository;
import com.extbridge.daemon.service.SettingsService;
import com.extbridge.helper.sky0458.model.LegacyPollTypes.*;
import com.extbridge.helper.sky0458.repo.LegacyPollRepository;
import com.extbridge.helper.sky0458.domain.LegacyPollDomain;
import com.extbridge.helper.sky0458.service.LegacyPollService;
import java.util.*;
import java.nio.file.*;
public class LegacyRulesTest {
    static int checks;
    static void ok(boolean b,String t){if(!b)throw new AssertionError(t);checks++;System.out.println("PASS "+t);}
    static class PollRepo implements LegacyPollRepository<Status,String,String,String>{
        Status s=new Status();int tasks,system,telemetry;
        public Status status(){return s;}
        public List<String> tasks(){tasks++;return Arrays.asList("task");}
        public String system(){system++;return "system";}
        public String telemetry(){telemetry++;return "telemetry";}
    }
    static SettingsDomain.DisplayValidation displayValidation(){return new SettingsDomain.DisplayValidation(){
        public boolean validDims(int w,int h){return com.extbridge.common.domain.DisplaySettings.validDims(w,h);}
        public float clampFps(float fps,float fallback){return com.extbridge.common.domain.DisplaySettings.clampFps(fps,fallback);}
        public int normalizeRotation(int rotation){return com.extbridge.common.domain.DisplaySettings.normalizeRotation(rotation);}
    };}
    public static void main(String[] args)throws Exception{
        Path temp=Files.createTempDirectory("skybridge-test"),config=temp.resolve("config"),rules=temp.resolve("rules");
        try{
            SettingsService svc=new SettingsService(new SettingsDomain(new FileSettingsRepository(config,rules),displayValidation()));
            SettingsDomain.Config def=new SettingsDomain.Config(2560,1440,240,60,1,0,1,false);
            ok(svc.load(def)==null,"F05 absent fork config no migration");
            SettingsDomain.Config c=SettingsDomain.parse("1920,1080,200,59.94,0,-1,1,2",def,displayValidation());
            ok(c.hasUserConf&&c.rotation==3&&c.sideMode==2&&c.fullscreen==0,"F05 old eight-column config");
            svc.save(c);
            ok(Files.readString(config).equals("1920,1080,200,59.94,0,3,0,2\n"),"F05 file persisted with mirror startup zero");
            ok(svc.load(def).w==1920,"F05 actual repository roundtrip");
            SettingsDomain.Config bad=SettingsDomain.parse("1920,1080,200,NaN,0,broken,1,2",def,displayValidation());
            ok(bad.w==1920&&bad.fps==60&&bad.fullscreen==0&&bad.rotation==0&&bad.sideMode==1,"F05 old partial malformed prefix preserved");
            ok(svc.loadRules().entries.get("com.phoenix.read")==1,"F08 default application rule");
            Files.write(rules,Arrays.asList("a.b=1","c.d=2","e.f=3","evil;=2","a.b=2"));
            SettingsDomain.Rules loaded=svc.loadRules();
            ok(loaded.rewrite&&loaded.entries.size()==2&&loaded.entries.get("a.b")==2,"F08 malformed/retired/duplicate rules");
            svc.saveRules(loaded.entries);
            ok(Files.readString(rules).equals("a.b=2\nc.d=2\n"),"F08 persisted lexical file policy");
            Files.delete(config);Files.createSymbolicLink(config,rules.getFileName());
            svc.save(c);
            ok(Files.isSymbolicLink(config)&&Files.readString(rules).equals("a.b=2\nc.d=2\n"),"F01 no symlink target overwrite");
            PollRepo repo=new PollRepo();
            LegacyPollService<Status,String,String,String> poll=new LegacyPollService<>(new LegacyPollDomain<>(repo));
            Poll<Status,String,String,String> off=poll.read("last sys","last mir");
            ok(off.tasks==null&&!off.inMirrorSide&&repo.tasks==0&&repo.system==0&&repo.telemetry==0,"F06 offline avoids optional legacy calls");
            repo.s.connected=true;repo.s.vdId=21;
            Poll<Status,String,String,String> dex=poll.read("last sys","last mir");
            ok(dex.tasks.size()==1&&dex.system.equals("system")&&repo.telemetry==0,"F06 desktop polls tasks/system only");
            repo.s.mirrorMode=1;repo.s.vdId=-1;repo.s.sideVdId=22;
            Poll<Status,String,String,String> mir=poll.read("last sys","last mir");
            ok(mir.tasks==null&&mir.inMirrorSide&&mir.telemetry.equals("telemetry")&&repo.tasks==1,"F06 mirror polls sidebar telemetry");
            Path backup=temp.resolve("dim.bak");
            BrightnessService dim=new BrightnessService(new BrightnessDomain(new BrightnessBackupFile(backup)));
            ok(dim.write(new BrightnessRecord(1,100,.35f))&&dim.exists(),"F07 journal durable before dim");
            ok(dim.read().appliedLevel==-1&&!BrightnessDomain.externalVisibleChange(50,-1),"F07 three-field legacy recovery conservatively restores");
            ok(dim.write(new BrightnessRecord(1,100,.35f,2))&&dim.read().appliedLevel==2,"F07 optional applied-level checkpoint");
            ok(!BrightnessDomain.externalVisibleChange(2,2)&&BrightnessDomain.externalVisibleChange(55,2),"F07 don't confuse OEM dim readback with user change");
            ok(!dim.clearAfterVisible(1)&&dim.exists(),"F07 retain backup unverified brightness");
            ok(dim.clearAfterVisible(50)&&!dim.exists(),"F07 remove only after visible settings readback");
            ok(BrightnessDomain.restoreLevel(BrightnessDomain.parse("broken"))==800,"F07 corrupt fallback");
            Files.createSymbolicLink(backup,rules.getFileName());
            ok(!dim.write(new BrightnessRecord(0,99,.5f))&&Files.isSymbolicLink(backup),"F07 reject unsafe journal symlink");
            InputAssociationLease input=new InputAssociationLease();
            ok(input.bind("mouse",d->true)&&!input.bind("bad",d->false)&&input.ownedCount()==1,"F06 track only successful association");
            input.clear(d->false);
            ok(input.pending("mouse")&&!input.bind("mouse",d->true),"F06 failed restore retained, no retarget");
            input.clear(d->true);
            ok(input.ownedCount()==0,"F06 retry successful owned restore");
            final int[] calls={0,0};
            DisplayCatalog catalog=new DisplayCatalog(()->List.of(new Screen(50,"test","id50",true,true,2,false,false,1920,1080,0,160,60,0)));
            LegacyOutputRepository engine=new LegacyOutputRepository(){
                public int activeId(){return -1;} public boolean suspended(){return true;}
                public int[] ownedIds(){return new int[]{51};} public boolean selectionAllowed(){return true;}
                public void requestSelectedLegacy(){calls[0]++;} public void suspendLegacy(){calls[1]++;}
            };
            DisplayControlService control=new DisplayControlService(new DisplayLeaseDomain(99,catalog,engine));
            long gen=control.snapshot().screens.get(0).generation;
            ok(control.snapshot().owned()[0]==51,"F10 authenticated catalog has owned ids");
            ok(!control.select(98,50,gen)&&!control.select(99,50,gen+1)&&calls[0]==0,"F10 reject stale daemon epoch/generation without mutation");
            ok(control.select(99,50,gen)&&calls[0]==1,"F03 valid selected lease accepted");
            ok(!control.suspend(98)&&calls[1]==0&&control.suspend(99)&&calls[1]==1,"F03 valid suspension explicit, stale epoch rejected");
            TaskListRepository taskRepo=new TaskListRepository(){
                public List<TaskFacts> running(){return List.of(
                        new TaskFacts(1,1,0,"a.main",true,true),
                        new TaskFacts(2,2,7,"a.ext",true,true),
                        new TaskFacts(3,3,7,"b.ext",true,true),
                        new TaskFacts(4,4,7,"com.android.systemui",true,true));}
                public List<TaskFacts> recent(){List<TaskFacts> out=new ArrayList<>();
                    out.add(new TaskFacts(9,9,7,"a.main",false,false));
                    for(int i=0;i<15;i++)out.add(new TaskFacts(20+i,20+i,0,"recent."+i,false,false));return out;}
                public Map<Integer,Integer> windowModes(int id){return Map.of(2,5);}
            };
            List<TaskFacts.Row> rows=new TaskListService(new TaskListDomain(taskRepo)).list(7,true,"b.ext",null,Map.of());
            ok(rows.size()==10&&rows.get(0).pkg.equals("a.main")&&rows.get(0).taskId==1,"F05 package collapse and ordering retain original old task id");
            ok(rows.get(1).pkg.equals("a.ext")&&rows.get(1).flags==15,"F05 first visible ext/freeform bit shape");
            ok(rows.get(2).pkg.equals("b.ext")&&rows.get(2).flags==19,"F05 second ext + split flag, not first visible");
            ok(rows.stream().noneMatch(row->row.pkg.equals("com.android.systemui")),"F05 protected task omitted");
            Map<String,Object> prefs=new HashMap<>();
            MirrorPreferencesService mirror=new MirrorPreferencesService(new MirrorPreferencesDomain(new MirrorPreferencesRepository(){
                public String string(String k,String d){return (String)prefs.getOrDefault(k,d);}
                public int integer(String k,int d){return (Integer)prefs.getOrDefault(k,d);}
                public boolean bool(String k,boolean d){return (Boolean)prefs.getOrDefault(k,d);}
                public void write(Map<String,Object> updates){prefs.putAll(updates);}
            }));
            prefs.put("mirror_preset_slots","clock,battery");
            ok(mirror.rawPresets().equals("clock,battery,screendim")&&mirror.rawPresets().equals("clock,battery,screendim"),"F04 legacy preset migration once");
            mirror.presets(List.of("memo","unknown","memo"));
            ok(mirror.presets().equals(List.of("memo","memo")),"F04 legacy valid duplicate preset ordering preserved");
            mirror.customBg(0x00123456);
            ok(mirror.theme().equals("custom")&&mirror.customBg()==0xff123456,"F04 opaque custom background and theme atomic");
            mirror.speed(50);mirror.ratio(0,-1);mirror.widget(1,42);mirror.dock(false);
            ok(mirror.speed()==4&&mirror.ratio(0)==0&&mirror.widget(1)==42&&!mirror.dock(),"F04 preference bounds and separate slot");
            mirror.memo(null);ok(mirror.memo().isEmpty(),"F08 null memo preserve empty");
            System.out.println("TOTAL LEGACY "+checks+" checks");
        }finally{
            try(var paths=Files.walk(temp)){paths.sorted(Comparator.reverseOrder()).forEach(p->{try{Files.deleteIfExists(p);}catch(Exception ignored){}});}
        }
    }
}
