package com.extbridge.daemon.model;
/** Accepted injection callback vs explicit-target addressing; neither is physical input observation. */
public final class InjectionOutcome {
    public final boolean accepted,stamped;
    public InjectionOutcome(boolean accepted,boolean stamped){this.accepted=accepted;this.stamped=stamped;}
}
