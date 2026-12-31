package com.extbridge.daemon.service;
import com.extbridge.daemon.domain.TaskAuthorityDomain;
public final class TaskAuthorityService{
    private final TaskAuthorityDomain domain;
    public TaskAuthorityService(TaskAuthorityDomain domain){this.domain=domain;}
    public static boolean validPackage(String pkg){return TaskAuthorityDomain.validPackage(pkg);}
    public static boolean validClass(String cls){return TaskAuthorityDomain.validClass(cls);}
    public static boolean protectedTask(String pkg){return TaskAuthorityDomain.protectedTask(pkg);}
    public boolean allowedLaunch(String pkg,String cls){return domain.allowedLaunch(pkg,cls);}
    public boolean allowedTask(int id,String pkg,boolean settings){return domain.allowedTask(id,pkg,settings);}
    public int findTaskId(String pkg){return domain.findTaskId(pkg);}
}
