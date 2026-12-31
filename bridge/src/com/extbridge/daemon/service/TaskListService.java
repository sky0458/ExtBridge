package com.extbridge.daemon.service;
import com.extbridge.daemon.domain.TaskListDomain;
import com.extbridge.daemon.model.TaskFacts;
import java.util.List;
import java.util.Map;
public final class TaskListService {
    private final TaskListDomain domain;
    public TaskListService(TaskListDomain domain){this.domain=domain;}
    public List<TaskFacts.Row> list(int vdId,boolean split,String slot0,String slot1,Map<String,Integer> appMode){
        return domain.list(vdId,split,slot0,slot1,appMode);
    }
}
