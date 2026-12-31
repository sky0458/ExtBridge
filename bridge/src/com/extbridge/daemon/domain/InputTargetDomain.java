package com.extbridge.daemon.domain;
/** Explicit non-default target must be addressable; never treat missing
 * DisplayId stamping as permission to inject into Android's default display. */
public final class InputTargetDomain {
    private InputTargetDomain(){}
    public static boolean canAddress(int targetDisplayId,boolean displayIdSetterAvailable){
        return targetDisplayId==0||(targetDisplayId>0&&displayIdSetterAvailable);
    }
}
