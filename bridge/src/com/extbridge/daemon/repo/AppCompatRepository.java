package com.extbridge.daemon.repo;
import java.util.Map;
import com.extbridge.daemon.model.AppRuleSnapshot;
public interface AppCompatRepository {
    interface LaunchTarget{void relaunch(int displayId,int mode) throws Exception;}
    AppRuleSnapshot load();
    void save(Map<String,Integer> entries);
    String shell(String... args);
    LaunchTarget prepare(String pkg);
    int desktopId();int mirrorMode();void notifyHelper();
}
