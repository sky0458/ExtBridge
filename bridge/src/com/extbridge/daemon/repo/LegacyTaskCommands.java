package com.extbridge.daemon.repo;
import com.extbridge.daemon.model.LegacySplitStatus;
import com.extbridge.daemon.model.TaskFacts;
import java.util.List;
import java.util.Map;
public interface LegacyTaskCommands {
    boolean useHalfPicker();
    void launchLauncher();
    boolean launchComponent(String pkg,String cls);
    List<TaskFacts.Row> tasks();
    boolean switchToTask(int tid,String pkg);
    boolean removeTask(int tid);
    int appMode(String pkg);
    boolean mirrorMode();
    void applyAppModeCompat(String pkg,int mode);
    Map<String,Integer> appModes();
    boolean setAppMode(String pkg,int mode,int restart);
    void resetAppModes();
    boolean splitAction(int action,int arg,String pkg,String cls);
    LegacySplitStatus splitStatus();
    int setTaskWindowMode(int tid,String pkg,int enableFreeform);
    boolean minimize(int tid,String pkg);
}
