import com.extbridge.daemon.model.TaskAuthorityFact;
import com.extbridge.daemon.repo.TaskAuthorityRepository;
import com.extbridge.daemon.domain.TaskAuthorityDomain;
import com.extbridge.daemon.service.TaskAuthorityService;
import java.util.*;
public final class TaskAuthorityTest{
    static final class Repo implements TaskAuthorityRepository{
        int uid=-1,vd=5,packageQueries,launcherQueries,taskQueries,recentQueries;
        boolean component,launcher,throwsQuery;
        TaskAuthorityFact matched;
        List<TaskAuthorityFact> running=List.of(),recent=List.of();
        public int verifiedHelperUid(){return uid;}
        public boolean canLaunchComponent(String p,String c){packageQueries++;return component;}
        public boolean hasLauncher(String p){launcherQueries++;return launcher;}
        public int externalDisplayId(){return vd;}
        public TaskAuthorityFact firstMatchingTask(int id){taskQueries++;if(throwsQuery)throw new IllegalStateException();return matched;}
        public List<TaskAuthorityFact> running(){return running;}
        public List<TaskAuthorityFact> recent(){recentQueries++;return recent;}
    }
    static void ok(boolean condition,String label){if(!condition)throw new AssertionError(label);System.out.println("PASS "+label);}
    static TaskAuthorityFact f(int id,int display,String pkg){return new TaskAuthorityFact(id,display,pkg);}
    public static void main(String[] args){
        Repo r=new Repo();TaskAuthorityService s=new TaskAuthorityService(new TaskAuthorityDomain(r));
        ok(!s.allowedLaunch("com.app;evil","com.app.Main")&&!s.allowedLaunch("com.app","com.app;Bad")&&r.packageQueries==0,"T5 launch rejects invalid package/class before PM");
        ok(!s.allowedLaunch("com.extbridge.helper.sky0458","com.extbridge.helper.sky0458.LauncherActivity")&&r.packageQueries==0,"T5 unverified helper cannot launch own desktop");
        r.uid=10100;ok(s.allowedLaunch("com.extbridge.helper.sky0458","com.extbridge.helper.sky0458.LauncherActivity")&&!s.allowedLaunch("com.extbridge.helper.sky0458","com.extbridge.helper.sky0458.MainActivity")&&r.packageQueries==0,"T5 verified helper only explicit legacy launcher");
        ok(!s.allowedLaunch("com.android.systemui","com.android.systemui.Panel")&&r.packageQueries==0,"T5 protected system UI never reaches launcher query");
        r.component=true;ok(s.allowedLaunch("com.app","com.app.Main")&&r.packageQueries==1,"T5 normal components use original PM capability");
        ok(!s.allowedTask(0,null,false)&&r.taskQueries==0,"T5 nonpositive task rejected before observation");
        r.matched=f(3,5,"com.android.permissioncontroller");ok(!s.allowedTask(3,null,false)&&r.launcherQueries==0,"T5 protected task denied even on selected display");
        r.matched=f(3,5,"com.app");ok(!s.allowedTask(3,"com.other",false)&&r.launcherQueries==0,"T5 expected package mismatch denies first matched task");
        ok(s.allowedTask(3,"com.app",true)&&r.launcherQueries==0,"T5 valid selected display allows without launcher lookup");
        r.matched=f(4,0,"com.android.settings");ok(!s.allowedTask(4,null,true)&&r.launcherQueries==0,"T5 snapshot Settings off external display denied");
        r.launcher=true;ok(s.allowedTask(4,null,false)&&r.launcherQueries==1,"T5 legacy non-snapshot Settings path uses launcher observation");
        r.throwsQuery=true;ok(!s.allowedTask(4,null,false),"T5 task observation exception fails closed");
        r.throwsQuery=false;r.running=List.of(f(1,0,"com.app"),f(2,5,"com.app"));r.recent=List.of(f(9,2,"com.app"));
        ok(s.findTaskId("com.app")==2&&r.recentQueries==0,"T5 task lookup prioritizes selected external running task");
        r.running=List.of(f(-1,5,"com.app"),f(1,0,"com.app"));ok(s.findTaskId("com.app")==1&&r.recentQueries==0,"T5 task lookup falls back to positive running id");
        r.running=List.of();ok(s.findTaskId("com.app")==9&&r.recentQueries==1,"T5 task lookup then recent task and original id priority");
        ok(s.findTaskId(null)==-1&&s.findTaskId("missing")==-1,"T5 task lookup absent default");
    }
}
