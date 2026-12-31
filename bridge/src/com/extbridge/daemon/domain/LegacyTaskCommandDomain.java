package com.extbridge.daemon.domain;
import com.extbridge.daemon.repo.LegacyTaskCommands;
import com.extbridge.daemon.model.*;
import java.util.List;
import java.util.Map;

/** Legacy task command semantics, not an expansion of launch/control authority. */
public final class LegacyTaskCommandDomain {
    private final LegacyTaskCommands repo;
    public LegacyTaskCommandDomain(LegacyTaskCommands repo){this.repo=repo;}
    public void relaunch(){if(repo.useHalfPicker())repo.launchLauncher();else repo.minimize(-1,null);}
    public boolean launchComponent(String pkg,String cls){return repo.launchComponent(pkg,cls);}
    public List<TaskFacts.Row> tasks(){return repo.tasks();}
    public boolean switchToTask(int tid,String pkg){return repo.switchToTask(tid,pkg);}
    public boolean removeTask(int tid){return repo.removeTask(tid);}
    public int prepareApp(String pkg){int mode=repo.appMode(pkg);if(!repo.mirrorMode())repo.applyAppModeCompat(pkg,mode);return mode;}
    public String appModes(){
        StringBuilder sb=new StringBuilder();
        for(Map.Entry<String,Integer> e:repo.appModes().entrySet()){
            if(e.getValue()==null||e.getValue()==0)continue;
            if(sb.length()>0)sb.append(';');
            sb.append(e.getKey()).append('=').append(e.getValue());
        }
        return sb.toString();
    }
    public boolean setAppMode(String pkg,int mode,int restart){return repo.setAppMode(pkg,Math.max(0,Math.min(2,mode)),restart);}
    public void resetAppModes(){repo.resetAppModes();}
    public boolean splitAction(int action,int arg,String pkg,String cls){return repo.splitAction(action,arg,pkg,cls);}
    public LegacySplitStatus splitStatus(){return repo.splitStatus();}
    public int setTaskWindowMode(int tid,String pkg,int enableFreeform){return repo.setTaskWindowMode(tid,pkg,enableFreeform);}
    public boolean minimize(int tid,String pkg){return repo.minimize(tid,pkg);}
}
