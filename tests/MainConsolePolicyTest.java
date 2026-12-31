import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.repo.*;
import com.extbridge.helper.sky0458.domain.*;
import com.extbridge.helper.sky0458.service.*;
import java.util.*;
public final class MainConsolePolicyTest{
    static void ok(boolean b,String label){if(!b)throw new AssertionError(label);System.out.println("PASS "+label);}
    static final class Permission implements CorePermissionsRepository<String>,OnboardingPreferencesRepository<String>{
        boolean runtimeDenied=true,notify=true,overlay=true,rationale,active;int enabled=1;
        String services="com.extbridge.helper.sky0458/.NavAssistService";
        Set<OnboardingFlag> flags=EnumSet.noneOf(OnboardingFlag.class);
        public boolean notifRuntimeDenied(String c){return runtimeDenied;}
        public boolean notificationsEnabled(String c){return notify;}
        public boolean notificationRationale(String c){return rationale;}
        public boolean overlayAllowed(String c){return overlay;}
        public boolean accessibilityRunning(){return active;}
        public int accessibilityEnabled(String c){return enabled;}
        public String enabledAccessibilityServices(String c){return services;}
        public String packageName(String c){return "com.extbridge.helper.sky0458";}
        public boolean get(String c,OnboardingFlag f){return flags.contains(f);}
        public void mark(String c,OnboardingFlag f){flags.add(f);}
    }
    static final class Prefs implements MirrorPreferencesRepository{
        final Map<String,Object> data=new HashMap<>();final List<String> calls;
        Prefs(List<String> calls){this.calls=calls;}
        public String string(String k,String v){return (String)data.getOrDefault(k,v);}
        public int integer(String k,int v){return (Integer)data.getOrDefault(k,v);}
        public boolean bool(String k,boolean v){return (Boolean)data.getOrDefault(k,v);}
        public void write(Map<String,Object> changes){calls.add("write");data.putAll(changes);}
    }
    static final class WidgetRepo implements WidgetCatalogRepository<String,String,String,String>{
        final List<String> calls=new ArrayList<>();
        public List<WidgetCatalogItem<String,String>> list(String c){return List.of(new WidgetCatalogItem<>("b",null,"Zed","B"),new WidgetCatalogItem<>("a",null,"apple","A"));}
        public String label(String c,int id){calls.add("label");return "Label";}
        public String info(String c,int id){return "provider";}
        public String host(String c){return "host";}
        public WidgetAllocation<String> allocate(String c,String p){calls.add("allocate");return new WidgetAllocation<>("host",5,false);}
        public void delete(String h,int id){calls.add("delete="+id);}
    }
    public static void main(String[] args){
        MonitorRecommendationService rec=new MonitorRecommendationService();
        MonitorRecommendation m=rec.recommend("1:3840x2160@30;2:2560x1440@59.94;3:2560x1440@120;4:2560x1440@144",0,0,0);
        ok(m.modeId==3&&m.width==2560&&m.height==1440&&m.dpi==240&&m.fps==120&&m.rotation==0,"T5 monitor prefers >=49.5Hz then area and capped rate tie-break");
        m=rec.recommend("a:800x600@60;9:300x300@99;7:1920x1080@bad",0,0,0);
        ok(m.modeId==7&&m.fps==60f&&m.dpi==200,"T5 malformed entries skipped and legacy default FPS preserved");
        m=rec.recommend("",1920,1080,75);ok(m.modeId==-1&&m.width==1920&&m.fps==75&&m.dpi==200,"T5 no mode list uses last measured physical facts");
        m=rec.recommend("",100,100,15);ok(m.width==2560&&m.height==1440&&m.fps==60&&m.dpi==240,"T5 missing physical facts use original recommended fallback");
        Permission p=new Permission();OnboardingService<String> onboard=new OnboardingService<>(new OnboardingDomain<>(p,p));
        ok(!onboard.notif("app")&&onboard.firstNotifPrompt("app")&&!onboard.all("app"),"T5 denied Android notification remains ungranted");
        ok(onboard.requestNotifPopup("app")&&p.flags.contains(OnboardingFlag.NOTIF_ASKED)&&!onboard.firstNotifPrompt("app"),"T5 first notification request marks asked before UI prompt");
        ok(!onboard.requestNotifPopup("app"),"T5 already denied without rationale uses settings rather than popup");
        p.rationale=true;ok(onboard.requestNotifPopup("app"),"T5 Android rationale enables explicit notification popup");
        p.runtimeDenied=false;ok(onboard.all("app")&&!onboard.requestNotifPopup("app"),"T5 actual notification grant and all permission facts");
        p.services="com.extbridge.helper.sky0458/com.extbridge.helper.sky0458.NavAssistService";ok(onboard.a11y("app"),"T5 exact full accessibility service component recognized");
        p.enabled=0;ok(!onboard.a11y("app"),"T5 settings disabled prevents false accessibility grant");
        p.active=true;ok(onboard.a11y("app"),"T5 actual live accessibility owner is accepted");
        onboard.completeStartup("app");ok(onboard.startupDone("app")&&onboard.showDevGuide("app",false)&&!onboard.showDevGuide("app",false)&&!onboard.showDevGuide("app",true),"T5 first-launch and developer guide persistent flags");
        List<String> log=new ArrayList<>();Prefs prefs=new Prefs(log);prefs.data.put("mirror_widget_left_id",12);
        MirrorSettingsService<String> settings=new MirrorSettingsService<>(ctx->new MirrorPreferencesService(new MirrorPreferencesDomain(prefs)),
            new MirrorWidgetEffectsDomain<>(new MirrorWidgetEffectsRepository<String>(){
                public void delete(String c,int i){log.add("delete="+i);}public void changed(){log.add("refresh");}
            }));
        settings.setMirrorWidgetId("app",0,13);
        ok(log.equals(List.of("delete=12","write","refresh"))&&settings.getMirrorWidgetId("app",0)==13,"T5 previous widget deleted before new persisted id and live refresh");
        log.clear();settings.setMirrorWidgetId("app",0,13);ok(log.equals(List.of("write","refresh")),"T5 same widget id never deleted");
        log.clear();settings.setMirrorCursorSpeedIdx("app",3);ok(log.equals(List.of("write")),"T5 speed preference retains no forced overlay refresh");
        AppRulesService<String,String> rules=new AppRulesService<>(new AppRulesDomain<>(new AppRulesRepository<String,String>(){
            public Map<String,Integer> modes(){return Map.of("p.z",2);}
            public List<AppRuleFact<String>> query(String c){return List.of(new AppRuleFact<>("p.a","Alpha","A",0),new AppRuleFact<>("p.z","Zed","Z",0),new AppRuleFact<>("p.a","Duplicate","D",0));}
        }));
        List<AppRuleFact<String>> items=rules.list("app");ok(items.size()==2&&items.get(0).pkg.equals("p.z")&&items.get(0).mode==2&&items.get(1).label.equals("Alpha"),"T5 app rules use mode then label and first package identity");
        WidgetRepo wr=new WidgetRepo();WidgetCatalogService<String,String,String,String> widget=new WidgetCatalogService<>(new WidgetCatalogDomain<>(wr));
        ok(widget.list("app").get(0).title.equals("apple")&&widget.label("app",0)==null&&wr.calls.isEmpty(),"T5 widget catalog sorts titles and never queries unbound id");
        WidgetAllocation<String> alloc=widget.allocate("app","provider");ok(alloc.id==5&&!alloc.bound&&alloc.host.equals("host"),"T5 allocated widget id and explicit Android bind result stay distinct");
        ok(widget.needsConfigure(true,false)&&!widget.needsConfigure(true,true)&&!widget.needsConfigure(false,false),"T5 widget optional configuration rule");
        WidgetPendingService pending=widget.pending();pending.record(1,5);WidgetPending value=pending.take();ok(value.slot==1&&value.id==5&&!pending.active(),"T5 pending widget result takes original slot/id and clears state");
        widget.delete(alloc.host,5);widget.delete(alloc.host,0);ok(wr.calls.equals(List.of("allocate","delete=5")),"T5 widget cancellation deletes only valid allocated id");
    }
}
