package com.extbridge.daemon.model;
public final class SplitDesktopState {
    public final boolean active;public final float ratio;public final String slot0,slot1;
    public final int task0,task1,emptySlot;public final long lastAction;
    public SplitDesktopState(boolean active,float ratio,String slot0,String slot1,int task0,int task1,int emptySlot,long lastAction){
        this.active=active;this.ratio=ratio;this.slot0=slot0;this.slot1=slot1;this.task0=task0;this.task1=task1;this.emptySlot=emptySlot;this.lastAction=lastAction;
    }
}
