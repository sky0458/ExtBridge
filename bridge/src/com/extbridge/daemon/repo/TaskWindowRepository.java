package com.extbridge.daemon.repo;
import com.extbridge.daemon.model.TaskRect;
public interface TaskWindowRepository{
    boolean available();
    int windowingMode(int taskId);
    TaskRect bounds(int taskId);
    boolean applyTransaction(int taskId,Boolean top,int windowingMode,TaskRect bounds);
    void setWindowingModeFallback(int taskId,int mode);
    void clearAlwaysOnTopFallback(int taskId);
    void resize(int taskId,TaskRect bounds);
    void moveToDisplay(int taskId);
    void enableResizeable(int taskId);
    boolean bringSplitFront(int taskId,TaskRect bounds);
    boolean remove(int taskId);
}
