package com.extbridge.daemon.repo.manager;
import com.extbridge.daemon.model.TaskFacts;
import com.extbridge.daemon.repo.TaskListRepository;
import java.util.*;
import static com.extbridge.daemon.repo.manager.TaskReflection.*;

public final class AndroidTaskListRepository implements TaskListRepository {
    private final Object atm;
    public AndroidTaskListRepository(Object atm){this.atm=atm;}
    public List<TaskFacts> running(){return read("getTasks");}
    public List<TaskFacts> recent(){return read("getRecentTasks");}
    private List<TaskFacts> read(String query){
        List<TaskFacts> out=new ArrayList<>();
        List<?> tasks=invokeTaskQuery(atm,query);
        if(tasks==null)return out;
        for(Object task:tasks){
            if(task==null)continue;
            int tid=readIntField(task,"taskId",readIntField(task,"id",-1));
            out.add(new TaskFacts(tid,readIntField(task,"rootTaskId",tid),readIntField(task,"displayId",-1),
                    extractTaskPkg(task),readBoolField(task,"isVisible",false),readBoolField(task,"isRunning",false)));
        }
        return out;
    }
    public Map<Integer,Integer> windowModes(int vdId){
        Map<Integer,Integer> modes=new HashMap<>();
        if(atm==null)return modes;
        try{
            List<?> rootInfos=vdId>0?(List<?>)atm.getClass().getMethod("getAllRootTaskInfosOnDisplay",int.class).invoke(atm,vdId)
                    :(List<?>)atm.getClass().getMethod("getAllRootTaskInfos").invoke(atm);
            if(rootInfos!=null)for(Object info:rootInfos){
                if(info==null)continue;
                int id=info.getClass().getField("taskId").getInt(info),mode=0;
                try{
                    Object cfg=info.getClass().getField("configuration").get(info);
                    if(cfg!=null){Object wc=cfg.getClass().getField("windowConfiguration").get(cfg);
                        if(wc!=null)mode=(int)wc.getClass().getMethod("getWindowingMode").invoke(wc);}
                }catch(Throwable ignored){}
                modes.put(id,mode);
            }
        }catch(Throwable ignored){}
        return modes;
    }
}
