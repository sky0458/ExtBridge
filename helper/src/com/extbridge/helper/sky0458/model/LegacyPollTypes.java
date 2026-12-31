package com.extbridge.helper.sky0458.model;
import java.util.List;
/** Pure facts separating remote transport/desktop/mirror from controller rendering. */
public final class LegacyPollTypes {
    private LegacyPollTypes(){}
    public static class Status {
        public boolean connected;
        public int extId=-1,vdId=-1,mirrorMode=0,sideVdId=-1;
    }
    public static final class Poll<S extends Status,T,Y,M> {
        public final S status;
        public final List<T> tasks;
        public final Y system;
        public final M telemetry;
        public final boolean inMirrorSide;
        public Poll(S status,List<T> tasks,Y system,M telemetry,boolean inMirrorSide){
            this.status=status;this.tasks=tasks;this.system=system;this.telemetry=telemetry;this.inMirrorSide=inMirrorSide;
        }
    }
}
