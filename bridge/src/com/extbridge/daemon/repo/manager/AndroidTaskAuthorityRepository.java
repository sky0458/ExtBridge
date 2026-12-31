package com.extbridge.daemon.repo.manager;
import android.content.Context;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.ActivityInfo;
import com.extbridge.daemon.model.TaskAuthorityFact;
import com.extbridge.daemon.repo.TaskAuthorityRepository;
import java.util.AbstractList;
import java.util.List;
import java.util.function.Supplier;
import java.util.function.IntSupplier;
import static com.extbridge.daemon.repo.manager.TaskReflection.*;
/** Exact legacy task-id fallbacks and PM component/launcher queries. */
public final class AndroidTaskAuthorityRepository implements TaskAuthorityRepository {
    private final Supplier<Context> context;
    private final Supplier<Object> atm;
    private final IntSupplier verifiedUid,displayId;
    public AndroidTaskAuthorityRepository(Supplier<Context> ctx,Supplier<Object> atm,IntSupplier uid,IntSupplier displayId){
        context=ctx;this.atm=atm;verifiedUid=uid;this.displayId=displayId;
    }
    public int verifiedHelperUid(){return verifiedUid.getAsInt();}
    public int externalDisplayId(){return displayId.getAsInt();}
    public boolean canLaunchComponent(String pkg,String cls){
        Context ctx=context.get();if(ctx==null)return false;
        try {
            PackageManager pm = ctx.getPackageManager();
            Intent q = new Intent(Intent.ACTION_MAIN, null)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setComponent(new ComponentName(pkg, cls));
            List<ResolveInfo> ris = pm.queryIntentActivities(q, 0);
            if (ris != null && !ris.isEmpty()) return true;
            ActivityInfo ai = pm.getActivityInfo(new ComponentName(pkg, cls), 0);
            return ai != null && ai.enabled && ai.exported && (ai.permission == null || ai.permission.isEmpty());
        } catch (Throwable ignored) {
            return false;
        }
    }
    public boolean hasLauncher(String pkg){
        Context ctx=context.get();
        return ctx!=null&&ctx.getPackageManager().getLaunchIntentForPackage(pkg)!=null;
    }
    private int taskId(Object t,String qName){
        return "getRecentTasks".equals(qName)
                ? readIntField(t, "taskId", readIntField(t, "persistentId", readIntField(t, "id", -1)))
                : readIntField(t, "taskId", readIntField(t, "id", -1));
    }
    public TaskAuthorityFact firstMatchingTask(int taskId){
        for(String qName:new String[]{"getTasks","getRecentTasks"}){
            List<?> list=invokeTaskQuery(atm.get(),qName);
            if(list==null)continue;
            for(Object t:list){
                if(t==null)continue;
                int tid=taskId(t,qName);
                if(tid!=taskId)continue;
                String pkg=extractTaskPkg(t);
                int did=readIntField(t,"displayId",-1);
                return new TaskAuthorityFact(tid,did,pkg);
            }
        }
        return null;
    }
    private List<TaskAuthorityFact> query(String name){
        List<?> list=invokeTaskQuery(atm.get(),name);
        if(list==null)return null;
        // Lazy observation retains first-match semantics and avoids reading later tasks after selection.
        return new AbstractList<TaskAuthorityFact>(){
            @Override public int size(){return list.size();}
            @Override public TaskAuthorityFact get(int index){
                Object t=list.get(index);
                if(t==null)return null;
                return new TaskAuthorityFact(taskId(t,name),readIntField(t,"displayId",-1),extractTaskPkg(t));
            }
        };
    }
    public List<TaskAuthorityFact> running(){return query("getTasks");}
    public List<TaskAuthorityFact> recent(){return query("getRecentTasks");}
}
