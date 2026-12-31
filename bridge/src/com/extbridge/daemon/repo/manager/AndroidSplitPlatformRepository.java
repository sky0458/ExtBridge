package com.extbridge.daemon.repo.manager;
import android.app.ActivityOptions;
import android.content.*;
import android.graphics.Rect;
import java.lang.reflect.Method;
import java.util.*;
import java.util.function.*;
import com.extbridge.daemon.model.*;
import com.extbridge.daemon.repo.SplitPlatformRepository;
public final class AndroidSplitPlatformRepository implements SplitPlatformRepository {
    private final Supplier<Context> context;private final Supplier<Object> atm;private final Supplier<Method> start;private final IntSupplier id;
    public AndroidSplitPlatformRepository(Supplier<Context> ctx,Supplier<Object> atm,Supplier<Method> start,IntSupplier id){this.context=ctx;this.atm=atm;this.start=start;this.id=id;}
    public int displayId(){return id.getAsInt();}
    public boolean available(){return atm.get()!=null;}
    public boolean hasLaunchIntent(String pkg){return context.get()!=null&&context.get().getPackageManager().getLaunchIntentForPackage(pkg)!=null;}
    public List<SplitTaskCandidate> candidates(boolean recent){
        List<?> list=TaskReflection.invokeTaskQuery(atm.get(),recent?"getRecentTasks":"getTasks");List<SplitTaskCandidate> result=new ArrayList<>();
        if(list==null)return result;
        for(Object t:list){if(t==null)continue;
            int tid=TaskReflection.readIntField(t,"taskId",recent?TaskReflection.readIntField(t,"persistentId",TaskReflection.readIntField(t,"id",-1)):TaskReflection.readIntField(t,"id",-1));
            result.add(new SplitTaskCandidate(TaskReflection.readIntField(t,"displayId",-1),tid,TaskReflection.extractTaskPkg(t)));
        }
        return result;
    }
    public int findLauncher() {
        if (displayId() <= 0 || atm.get() == null) return -1;
        try {
            List<?> running = TaskReflection.invokeTaskQuery(atm.get(),"getTasks");
            if (running != null) {
                for (Object t : running) {
                    if (t == null) continue;
                    int did = TaskReflection.readIntField(t, "displayId", -1);
                    if (did != displayId()) continue;
                    String pkg = TaskReflection.extractTaskPkg(t);
                    if (!"com.extbridge.helper.sky0458".equals(pkg)) continue;
                    Object top = null;
                    try { top = t.getClass().getField("topActivity").get(t); } catch (Throwable ignored) {}
                    if (top == null) {
                        try { top = t.getClass().getField("baseActivity").get(t); } catch (Throwable ignored) {}
                    }
                    if (top instanceof ComponentName && ((ComponentName) top).getClassName().contains("LauncherActivity")) {
                        int tid = TaskReflection.readIntField(t, "taskId", TaskReflection.readIntField(t, "id", -1));
                        if (tid > 0) return tid;
                    }
                }
            }
            List<?> infos = (List<?>) atm.get().getClass()
                    .getMethod("getAllRootTaskInfosOnDisplay", int.class)
                    .invoke(atm.get(), displayId());
            if (infos != null) {
                for (Object info : infos) {
                    if (info == null) continue;
                    Object top = null;
                    try { top = info.getClass().getField("topActivity").get(info); } catch (Throwable ignored) {}
                    if (top instanceof ComponentName) {
                        ComponentName cn = (ComponentName) top;
                        if ("com.extbridge.helper.sky0458".equals(cn.getPackageName())
                                && cn.getClassName().contains("LauncherActivity")) {
                            return info.getClass().getField("taskId").getInt(info);
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}
        return -1;
    }
    public boolean launch(String pkg,String cls,TaskRect bounds,boolean launcher){
        if(start.get()==null||(!launcher&&context.get()==null))return false;
        try{
            Intent intent;
            if(launcher){
                intent=new Intent();intent.setComponent(new ComponentName("com.extbridge.helper.sky0458","com.extbridge.helper.sky0458.LauncherActivity"));
            }else if(cls!=null&&!cls.isEmpty()){
                intent=new Intent();intent.setComponent(new ComponentName(pkg,cls));
            }else{intent=context.get().getPackageManager().getLaunchIntentForPackage(pkg);}
            if(intent==null)return false;
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            if(launcher)intent.putExtra("extId",displayId());
            ActivityOptions opts=ActivityOptions.makeBasic();opts.setLaunchDisplayId(displayId());
            opts.setLaunchBounds(new Rect(bounds.left,bounds.top,bounds.right,bounds.bottom));
            try{ActivityOptions.class.getMethod("setLaunchWindowingMode",int.class).invoke(opts,6);}catch(Throwable ignored){}
            start.get().invoke(atm.get(),null,"com.android.shell",null,intent,null,null,null,0,0,null,opts.toBundle());
            return true;
        }catch(Throwable ignored){return false;}
    }
}
