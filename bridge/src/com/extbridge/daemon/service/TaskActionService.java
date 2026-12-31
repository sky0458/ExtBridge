package com.extbridge.daemon.service;
import com.extbridge.daemon.domain.TaskActionDomain;
import java.util.ArrayList;
public final class TaskActionService{
    private final TaskActionDomain d;public TaskActionService(TaskActionDomain d){this.d=d;}
    public boolean launch(String p,String c){return d.launchComponent(p,c);}
    public boolean switchTask(int t,String p){return d.switchToTask(t,p);}
    public int liveMode(int id,String p,int mode){return d.setLiveMode(id,p,mode);}
    public boolean remove(int id){return d.remove(id);}
    public boolean minimize(int id,String p){return d.minimize(id,p);}
    public boolean helperTopDisplay0(){return d.helperTopDisplay0();}
    public void rescue(int id){d.rescueSide(id);}
    public ArrayList<Integer> collect(int id){return d.collect(id);}
    public void moveExisting(int t,int display){d.moveExisting(t,display);}
    public void enforce(boolean apply){d.enforceRunningExtTasksFullscreen(apply);}
    public void sanitize(boolean startup){d.sanitizeSystemHomeTasks(startup);}
}
