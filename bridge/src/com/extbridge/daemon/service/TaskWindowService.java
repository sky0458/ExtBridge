package com.extbridge.daemon.service;
import com.extbridge.daemon.domain.TaskWindowDomain;
import com.extbridge.daemon.model.TaskRect;
public final class TaskWindowService {
    private final TaskWindowDomain domain;
    public TaskWindowService(TaskWindowDomain domain){this.domain=domain;}
    public int mode(int id){return domain.windowingMode(id);}
    public TaskRect bounds(int id){return domain.bounds(id);}
    public boolean remove(int id){return domain.remove(id);}
    public boolean bringSplitFront(int id,TaskRect r){return domain.bringSplitFront(id,r);}
    public void forceMode(int id,int mode){domain.forceWindowingMode(id,mode);}
    public void detachFullscreen(int id,boolean sync,int w,int h){domain.detachFullscreen(id,sync,w,h);}
    public void multiWindow(int id,TaskRect r,boolean force){domain.multiWindow(id,r,force);}
}
