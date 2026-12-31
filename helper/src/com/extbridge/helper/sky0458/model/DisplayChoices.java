package com.extbridge.helper.sky0458.model;

import com.extbridge.common.model.Screen;
import java.util.*;

/** Immutable cross-layer wire/use-case values; no Android or dependency on business layers. */
public final class DisplayChoices {
    private DisplayChoices(){}
    public static final class RemoteDisplay {
        public final int id;
        public final long generation;
        public final boolean legacy,presentation;
        public RemoteDisplay(int id,long generation,boolean legacy,boolean presentation) {
            this.id=id;this.generation=generation;this.legacy=legacy;this.presentation=presentation;
        }
    }
    public static final class Snapshot {
        public enum Transport { OFFLINE, UNSUPPORTED, READY }
        public final Transport transport;
        public final long epoch;
        public final int activeLegacy;
        public final boolean suspended;
        public final Set<Integer> owned;
        public final List<RemoteDisplay> displays;
        public Snapshot(Transport transport,long epoch,int activeLegacy,boolean suspended,
                        Set<Integer> owned,List<RemoteDisplay> displays) {
            this.transport=transport;this.epoch=epoch;this.activeLegacy=activeLegacy;this.suspended=suspended;
            this.owned=Collections.unmodifiableSet(new HashSet<>(owned));
            this.displays=Collections.unmodifiableList(new ArrayList<>(displays));
        }
        public static Snapshot unavailable(Transport transport) {
            return new Snapshot(transport,0,-1,false,Collections.emptySet(),Collections.emptyList());
        }
    }
    public static final class Choice {
        public final Screen local;
        public final RemoteDisplay remote;
        public final long epoch;
        public final boolean basicAllowed;
        public Choice(Screen local,RemoteDisplay remote,long epoch,boolean basicAllowed){
            this.local=local;this.remote=remote;this.epoch=epoch;this.basicAllowed=basicAllowed;
        }
        public boolean legacyAllowed(){return remote!=null&&remote.legacy;}
    }
}
