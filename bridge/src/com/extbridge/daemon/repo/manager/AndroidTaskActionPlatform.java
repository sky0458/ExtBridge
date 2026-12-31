package com.extbridge.daemon.repo.manager;
import android.app.ActivityOptions;
import android.content.*;
import android.os.Bundle;
import java.lang.reflect.Method;
import java.util.*;
import java.util.function.*;
import com.extbridge.daemon.model.RunningTaskFact;
import com.extbridge.daemon.repo.TaskActionPlatformRepository;
/** Actual task facts, launch intent/recents and ATM move/no-op compatibility paths. */
public final class AndroidTaskActionPlatform implements TaskActionPlatformRepository {
    private final Supplier<Context> ctx;private final Supplier<Object> atm;private final Supplier<Method> start;
    public AndroidTaskActionPlatform(Supplier<Context> ctx,Supplier<Object> atm,Supplier<Method> start){this.ctx=ctx;this.atm=atm;this.start=start;}
    public boolean available(){return atm.get()!=null;}
    public boolean launchAvailable(){return start.get()!=null;}
    public boolean packageLaunchAvailable(){return ctx.get()!=null&&start.get()!=null;}
    public static ActivityOptions options(int displayId, int mode) {
        ActivityOptions opts = ActivityOptions.makeBasic();
        opts.setLaunchDisplayId(displayId);
        if (displayId > 0) {
            try {
                // Freeform small window mode (5) is disallowed in DeX / Extended mode:
                // always explicitly pass WINDOWING_MODE_FULLSCREEN (1) + null launchBounds so
                // Xiaomi Workstation Mode (MiuiFreeform) / force_desktop_mode cannot hijack tasks into Freeform (5).
                opts.setLaunchBounds(null);
                ActivityOptions.class.getMethod("setLaunchWindowingMode", int.class).invoke(opts, 1);
            } catch (Throwable ignored) {}
        }
        return opts;
    }
    private static int extractTaskWindowingMode(Object t) {
        if (t == null) return 0;
        int wm = TaskReflection.readIntField(t, "windowingMode", 0);
        if (wm != 0) return wm;
        try {
            Object cfg = t.getClass().getField("configuration").get(t);
            if (cfg != null) {
                Object wc = cfg.getClass().getField("windowConfiguration").get(cfg);
                if (wc != null) {
                    Object r = wc.getClass().getMethod("getWindowingMode").invoke(wc);
                    if (r instanceof Integer) return (Integer) r;
                }
            }
        } catch (Throwable ignored) {}
        return 0;
    }
    private static boolean isLauncherTaskInfo(Object t) {
        if (t == null || !"com.extbridge.helper.sky0458".equals(TaskReflection.extractTaskPkg(t))) return false;
        try {
            Object top = null;
            try { top = t.getClass().getField("topActivity").get(t); } catch (Throwable ignored) {}
            if (top == null) {
                try { top = t.getClass().getField("baseActivity").get(t); } catch (Throwable ignored) {}
            }
            return (top instanceof ComponentName) && ((ComponentName) top).getClassName().contains("LauncherActivity");
        } catch (Throwable ignored) {
            return false;
        }
    }
    public boolean helperTopDisplay0() {
        try {
            List<?> tasks = TaskReflection.invokeTaskQuery(atm.get(),"getTasks");
            if (tasks != null) {
                for (Object t : tasks) {
                    if (t == null) continue;
                    int did = TaskReflection.readIntField(t, "displayId", 0);
                    if (did != 0) continue;
                    if (!TaskReflection.readBoolField(t, "isVisible", true)) continue;
                    return "com.extbridge.helper.sky0458".equals(TaskReflection.extractTaskPkg(t));
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }
    public List<RunningTaskFact> running(){
        List<?> raw=TaskReflection.invokeTaskQuery(atm.get(),"getTasks");if(raw==null)return null;
        List<RunningTaskFact> result=new ArrayList<>();
        for(Object t:raw){
            if(t==null)continue;
            Object top=TaskReflection.readObjField(t,"topActivity"),base=TaskReflection.readObjField(t,"baseActivity");
            result.add(new RunningTaskFact(TaskReflection.readIntField(t,"displayId",-1),TaskReflection.readIntField(t,"taskId",TaskReflection.readIntField(t,"id",-1)),
                TaskReflection.extractTaskPkg(t),TaskReflection.readBoolField(t,"isVisible",false),isLauncherTaskInfo(t),extractTaskWindowingMode(t),
                top instanceof ComponentName?((ComponentName)top).getClassName():"",base instanceof ComponentName?((ComponentName)base).getClassName():""));
        }
        return result;
    }
    public boolean launchComponent(String pkg,String cls,int id,int mode)throws Exception{
        Intent intent=new Intent();intent.setComponent(new ComponentName(pkg,cls));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        if("com.extbridge.helper.sky0458".equals(pkg))intent.putExtra("extId",id);
        Object rc=start.get().invoke(atm.get(),null,"com.android.shell",null,intent,null,null,null,0,0,null,options(id,mode).toBundle());
        return !(rc instanceof Integer)||(Integer)rc>=0;
    }
    public boolean launchPackage(String pkg,int id,int mode)throws Exception{
        Intent li=ctx.get().getPackageManager().getLaunchIntentForPackage(pkg);
        if(li==null)return false;
        li.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        start.get().invoke(atm.get(),null,"com.android.shell",null,li,null,null,null,0,0,null,options(id,mode).toBundle());
        return true;
    }
    public boolean recents(int tid,int displayId,int mode)throws Exception{
        Bundle b=options(displayId,mode).toBundle();
        for(Method m:atm.get().getClass().getMethods()){
            if(m.getName().equals("startActivityFromRecents")&&m.getParameterCount()==2){
                Object rc=m.invoke(atm.get(),tid,b);return !(rc instanceof Integer)||(Integer)rc>=0;
            }
        }return false;
    }
    public void move(int tid,int displayId){
        try{for(Method m:atm.get().getClass().getMethods())if(m.getName().equals("moveRootTaskToDisplay")&&m.getParameterCount()==2){m.invoke(atm.get(),tid,displayId);break;}}catch(Throwable ignored){}
    }
    public boolean rescueSide(int sideId){
        try{
            List<?> infos=(List<?>)atm.get().getClass().getMethod("getAllRootTaskInfosOnDisplay",int.class).invoke(atm.get(),sideId);
            if(infos==null||infos.isEmpty())return false;
            Method move=null;
            for(Method m:atm.get().getClass().getMethods())if(m.getName().equals("moveRootTaskToDisplay")&&m.getParameterCount()==2){move=m;break;}
            if(move==null)return false;
            for(Object t:infos){
                if(t==null)continue;int tid=TaskReflection.readIntField(t,"taskId",TaskReflection.readIntField(t,"id",-1));
                if(tid>0)try{move.invoke(atm.get(),tid,0);}catch(Throwable ignored){}
            }
            return true;
        }catch(Throwable ignored){return false;}
    }
}
