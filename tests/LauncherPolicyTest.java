import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.domain.*;
import com.extbridge.helper.sky0458.service.*;
import com.extbridge.helper.sky0458.repo.*;
import java.util.*;
public final class LauncherPolicyTest{
    static void ok(boolean b,String label){if(!b)throw new AssertionError(label);System.out.println("PASS "+label);}
    static final class Repo implements LauncherRepository<String,String,String,String>,LauncherRepository.Backend<String,String,String>{
        final List<String> log=new ArrayList<>();
        final LegacyStatusRecord status=new LegacyStatusRecord();
        boolean nav,daemon,localFails;
        public Backend<String,String,String> backend(){return this;}
        public List<LauncherApp<String>> queryApps(String c){return List.of(new LauncherApp<>("微信","com.chat","com.chat.Main","wei xin",null,"icon"),new LauncherApp<>("Browser","com.browser","com.browser.Main",null,null,null));}
        public void launchSettings(String c,String p,String cls,Runnable notify){log.add("settings0="+p);notify.run();}
        public void worker(Runnable r){log.add("worker");r.run();}
        public void launchExternal(String c,String p,String cls,int d,int m,Runnable fallback){log.add("external="+d+","+m);if(localFails)fallback.run();}
        public void launchDefault(String c,String p,String cls){log.add("default="+p);}
        public LegacyStatusRecord status(){log.add("status");return status;}
        public boolean binderConnected(){return true;}public void requestBinder(String c){}
        public void onBinder(Runnable r){}public void removeBinder(Runnable r){}public void start(String c){}
        public void dockHidden(boolean v){}public void setHost(String h,int d){}public void clearHost(String h){}public void hostTouch(float x,float y){}
        public boolean accessibilityRunning(){return nav;}
        public void assignSplit(int slot,int tid,String pkg,String cls){log.add("split="+slot+","+tid);}
        public boolean launchComponent(String p,String c){log.add("daemon="+p);return daemon;}
        public int prepareAppLaunch(String p){log.add("prepare");return 1;}
        public String wallpaper(boolean f){return null;}
        public Map<String,Integer> modes(){return Map.of();}
        public void setMode(String p,int m,boolean restart){}public void resetModes(){}
    }
    static LauncherApp<String> app(String p){return new LauncherApp<>("Settings",p,p+".Main",null,"settings",null);}
    public static void main(String[] args){
        Repo r=new Repo();LauncherService<String,String,String,String> s=new LauncherService<>(new LauncherDomain<>(r));
        List<LauncherApp<String>> apps=s.apps("app");
        ok(s.filter(apps," WX ").get(0).pkg.equals("com.chat")&&s.filter(apps,"weixin").size()==1&&s.filter(apps,"BROWSER").size()==1,"T5 launcher preserves pinyin initials/condensed/label search");
        ok(s.filter(apps,"com.chat").size()==1&&s.filter(apps,"none").isEmpty()&&s.filter(apps,null).size()==2,"T5 package and blank search semantics");
        ok(s.sortedModes(apps,Map.of("com.browser",1)).get(0).pkg.equals("com.browser"),"T5 custom app modes sort before default");
        s.launch("app",5,app("com.android.settings"),st->{},()->r.log.add("notice"));
        ok(r.log.equals(List.of("settings0=com.android.settings","notice")),"T5 no accessibility routes Settings explicitly to tablet");
        r.log.clear();r.nav=true;r.status.connected=true;r.status.splitActive=1;r.status.splitSlot0Pkg="";r.status.splitSlot1Pkg="com.other";
        s.launch("app",5,apps.get(0),st->r.log.add("cache"),()->{});
        ok(r.log.equals(List.of("worker","status","cache","split=0,-1")),"T5 selected external empty split goes to original split command before normal launch");
        r.log.clear();r.status.splitActive=0;r.daemon=true;
        s.launch("app",5,apps.get(0),st->r.log.add("cache"),()->{});
        ok(r.log.equals(List.of("worker","status","cache","daemon=com.chat")),"T5 daemon shell launch has priority over ActivityOptions fallback");
        r.log.clear();r.daemon=false;r.localFails=true;
        s.launch("app",5,apps.get(0),st->r.log.add("cache"),()->{});
        ok(r.log.equals(List.of("worker","status","cache","daemon=com.chat","prepare","external=5,1","daemon=com.chat")),"T5 failed external fallback retains selected display and original daemon recovery");
        r.log.clear();s.launch("app",0,apps.get(0),st->{},()->{});
        ok(r.log.equals(List.of("worker","default=com.chat")),"T5 default display normal launcher path");
        r.status.virtW=2560;r.status.virtH=1440;
        LauncherLayout full=s.layout(r.status,2560,1440,2f),compact=s.layout(r.status,1000,1440,2f);
        ok(!full.compact&&full.columns==7&&compact.compact&&compact.columns==4,"T5 desktop adaptive column bounds and compact ratio");
        r.status.splitActive=1;r.status.splitSlot0Pkg="com.x";r.status.splitSlot1Pkg="";
        ok(s.layout(r.status,2560,1440,2f).singleEmpty,"T5 explicit empty split remains compact despite full width");
        List<String> hostLog=new ArrayList<>();LauncherHostService<Object> host=new LauncherHostService<>(new LauncherHostDomain<>(),()->hostLog.add("changed"));
        Object first=new Object(),next=new Object();host.set(first,5);host.set(next,7);host.clear(first);
        ok(host.state().host==next&&host.state().displayId==7&&hostLog.size()==2,"T5 old launcher stop cannot clear new host");
        host.clear(next);ok(host.state().host==null&&host.state().displayId==-1&&hostLog.size()==3,"T5 launcher host release publishes no display host");
    }
}
