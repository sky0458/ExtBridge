package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.RightClickDecision;
import java.util.function.BooleanSupplier;
public final class RightClickDomain{
    public RightClickDecision classify(boolean popover,boolean dex,boolean dock,BooleanSupplier task,BooleanSupplier split,boolean launcher,BooleanSupplier launcherHit){
        if(popover)return RightClickDecision.DISMISS_POPOVERS;
        if(dex){
            if(dock){if(task.getAsBoolean())return RightClickDecision.CONTEXT_CLICK;if(split.getAsBoolean())return RightClickDecision.TOGGLE_SPLIT;}
            if(launcher&&launcherHit.getAsBoolean())return RightClickDecision.CONTEXT_CLICK;
        }
        return RightClickDecision.BACK;
    }
}
