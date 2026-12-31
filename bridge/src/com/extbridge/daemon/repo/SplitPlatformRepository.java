package com.extbridge.daemon.repo;
import java.util.List;
import com.extbridge.daemon.model.*;
public interface SplitPlatformRepository {
    int displayId();
    boolean available();
    boolean hasLaunchIntent(String pkg);
    int findLauncher();
    List<SplitTaskCandidate> candidates(boolean recent);
    boolean launch(String pkg,String cls,TaskRect bounds,boolean launcher);
}
