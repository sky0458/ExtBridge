package com.extbridge.daemon.app;
import com.extbridge.daemon.domain.TaskListDomain;
import com.extbridge.daemon.repo.manager.AndroidTaskListRepository;
import com.extbridge.daemon.service.TaskListService;
public final class TaskListGraph {
    private TaskListGraph(){}
    public static TaskListService create(Object atm){return new TaskListService(new TaskListDomain(new AndroidTaskListRepository(atm)));}
}
