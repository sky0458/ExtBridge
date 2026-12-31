package com.extbridge.daemon.model;
/** Typed read-only task observations (old Java flags remain encoded in controller). */
public final class TaskFacts {
    public final int taskId,rootTaskId,displayId;
    public final String pkg;
    public final boolean visible,running;
    public TaskFacts(int taskId,int rootTaskId,int displayId,String pkg,boolean visible,boolean running){
        this.taskId=taskId;this.rootTaskId=rootTaskId;this.displayId=displayId;this.pkg=pkg;this.visible=visible;this.running=running;
    }
    public static final class Row {
        public final int taskId,flags;
        public final String pkg;
        public Row(int taskId,String pkg,int flags){this.taskId=taskId;this.pkg=pkg;this.flags=flags;}
    }
}
