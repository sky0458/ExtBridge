package com.extbridge.daemon.domain;
import com.extbridge.daemon.repo.TaskAuthorityRepository;
import com.extbridge.daemon.model.TaskAuthorityFact;
import java.util.List;
import java.util.regex.Pattern;
/** Legacy launch and task authority policy. Task queries never confer a new permission. */
public final class TaskAuthorityDomain{
    private static final Pattern PKG_NAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_]+(\\.[a-zA-Z0-9_]+)+$");
    private static final Pattern CLS_NAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_$]+(\\.[a-zA-Z0-9_$]+)+$");
    private final TaskAuthorityRepository repo;
    public TaskAuthorityDomain(TaskAuthorityRepository repo){this.repo=repo;}
    public static boolean validPackage(String pkg){
        return pkg != null && pkg.length() >= 3 && pkg.length() <= 160 && PKG_NAME_PATTERN.matcher(pkg).matches();
    }
    public static boolean validClass(String cls){
        return cls != null && cls.length() >= 3 && cls.length() <= 220 && CLS_NAME_PATTERN.matcher(cls).matches();
    }
    public static boolean protectedTask(String pkg){
        if (!validPackage(pkg) || TaskListDomain.skip(pkg)) return true;
        return "android".equals(pkg)
                || pkg.contains("permissioncontroller")
                || pkg.contains("packageinstaller")
                || pkg.contains("keychain")
                || pkg.contains("keyguard")
                || "com.android.phone".equals(pkg)
                || "com.android.server.telecom".equals(pkg);
    }
    public boolean allowedLaunch(String pkg,String cls){
        if(!validPackage(pkg)||!validClass(cls))return false;
        if("com.extbridge.helper.sky0458".equals(pkg))return "com.extbridge.helper.sky0458.LauncherActivity".equals(cls)&&repo.verifiedHelperUid()>0;
        if("android".equals(pkg)||"com.android.systemui".equals(pkg)||"com.miui.home".equals(pkg)||"com.miui.securitycenter".equals(pkg))return false;
        return repo.canLaunchComponent(pkg,cls);
    }
    public boolean allowedTask(int taskId,String expectedPkg,boolean blockDisplay0Settings){
        if(taskId<=0)return false;
        try{
            TaskAuthorityFact task=repo.firstMatchingTask(taskId);
            if(task==null||protectedTask(task.pkg))return false;
            if(expectedPkg!=null&&!expectedPkg.isEmpty()&&!expectedPkg.equals(task.pkg))return false;
            int external=repo.externalDisplayId();
            if(external>0&&task.displayId==external)return true;
            if(blockDisplay0Settings&&"com.android.settings".equals(task.pkg))return false;
            return repo.hasLauncher(task.pkg);
        }catch(Throwable ignored){}
        return false;
    }
    public int findTaskId(String pkg){
        if(pkg==null||pkg.isEmpty())return -1;
        List<TaskAuthorityFact> running=repo.running();
        if(running!=null){
            for(TaskAuthorityFact t:running)if(t!=null&&t.displayId==repo.externalDisplayId()&&pkg.equals(t.pkg)&&t.id>0)return t.id;
            for(TaskAuthorityFact t:running)if(t!=null&&pkg.equals(t.pkg)&&t.id>0)return t.id;
        }
        List<TaskAuthorityFact> recent=repo.recent();
        if(recent!=null)for(TaskAuthorityFact t:recent)if(t!=null&&pkg.equals(t.pkg)&&t.id>0)return t.id;
        return -1;
    }
}
