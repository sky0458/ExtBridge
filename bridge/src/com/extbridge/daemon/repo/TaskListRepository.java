package com.extbridge.daemon.repo;
import com.extbridge.daemon.model.TaskFacts;
import java.util.*;
public interface TaskListRepository {
    List<TaskFacts> running();
    List<TaskFacts> recent();
    Map<Integer,Integer> windowModes(int vdId);
}
