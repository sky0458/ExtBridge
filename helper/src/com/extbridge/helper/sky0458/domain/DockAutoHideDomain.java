package com.extbridge.helper.sky0458.domain;
/** Pure policy; controller still owns animation, Handler and view lifecycle. */
public final class DockAutoHideDomain {
    private DockAutoHideDomain(){}
    public enum Action { CANCEL_AND_SHOW, CANCEL, CANCEL_AND_HIDE, LEAVE, SCHEDULE }
    public static Action decide(boolean autoHide,boolean ime,boolean launcherHome,boolean panel,boolean splitMenu,
                                boolean taskBubble,boolean hovered,boolean trayPressed,boolean hidden,boolean scheduled,boolean forceDelay){
        if((!autoHide&&!ime)||launcherHome)return hidden?Action.CANCEL_AND_SHOW:Action.CANCEL;
        if(panel||splitMenu||taskBubble||hovered||trayPressed)return Action.CANCEL;
        if(ime&&!forceDelay)return hidden?Action.CANCEL:Action.CANCEL_AND_HIDE;
        if(hidden&&!forceDelay)return Action.LEAVE;
        if(!forceDelay&&scheduled)return Action.LEAVE;
        return Action.SCHEDULE;
    }
}
