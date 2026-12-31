package com.extbridge.daemon.repo;
import java.util.List;
import com.extbridge.daemon.model.RunningTaskFact;
public interface TaskActionPlatformRepository {
    boolean available();boolean launchAvailable();boolean packageLaunchAvailable();
    List<RunningTaskFact> running();
    boolean launchComponent(String pkg,String cls,int id,int mode)throws Exception;
    boolean launchPackage(String pkg,int id,int mode)throws Exception;
    boolean recents(int tid,int displayId,int mode)throws Exception;
    void move(int tid,int displayId);
    boolean rescueSide(int sideId);
    boolean helperTopDisplay0();
}
