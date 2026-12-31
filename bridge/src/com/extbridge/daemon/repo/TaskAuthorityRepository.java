package com.extbridge.daemon.repo;
import com.extbridge.daemon.model.TaskAuthorityFact;
import java.util.List;
public interface TaskAuthorityRepository{
    int verifiedHelperUid();
    boolean canLaunchComponent(String pkg,String cls);
    boolean hasLauncher(String pkg);
    int externalDisplayId();
    TaskAuthorityFact firstMatchingTask(int taskId);
    List<TaskAuthorityFact> running();
    List<TaskAuthorityFact> recent();
}
