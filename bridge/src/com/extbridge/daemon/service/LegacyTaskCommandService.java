package com.extbridge.daemon.service;
import com.extbridge.daemon.domain.LegacyTaskCommandDomain;
import com.extbridge.daemon.model.*;
import java.util.List;
public final class LegacyTaskCommandService {
    private final LegacyTaskCommandDomain domain;
    public LegacyTaskCommandService(LegacyTaskCommandDomain domain){this.domain=domain;}
    public void relaunch(){domain.relaunch();}
    public boolean launchComponent(String pkg,String cls){return domain.launchComponent(pkg,cls);}
    public List<TaskFacts.Row> tasks(){return domain.tasks();}
    public boolean switchToTask(int tid,String pkg){return domain.switchToTask(tid,pkg);}
    public boolean removeTask(int tid){return domain.removeTask(tid);}
    public int prepareApp(String pkg){return domain.prepareApp(pkg);}
    public String appModes(){return domain.appModes();}
    public boolean setAppMode(String pkg,int mode,int restart){return domain.setAppMode(pkg,mode,restart);}
    public void resetAppModes(){domain.resetAppModes();}
    public boolean splitAction(int action,int arg,String pkg,String cls){return domain.splitAction(action,arg,pkg,cls);}
    public LegacySplitStatus splitStatus(){return domain.splitStatus();}
    public int setTaskWindowMode(int tid,String pkg,int enableFreeform){return domain.setTaskWindowMode(tid,pkg,enableFreeform);}
    public boolean minimize(int tid,String pkg){return domain.minimize(tid,pkg);}
}
