package com.extbridge.daemon.model;
/** Reported task facts; nullable package retains legacy Android observation semantics. */
public final class RunningTaskFact {
    public final int displayId,taskId,windowMode;public final String pkg,topClass,baseClass;public final boolean visible,launcher;
    public RunningTaskFact(int did,int tid,String pkg,boolean visible,boolean launcher,int wm,String top,String base){
        displayId=did;taskId=tid;this.pkg=pkg;this.visible=visible;this.launcher=launcher;windowMode=wm;topClass=top;baseClass=base;
    }
}
