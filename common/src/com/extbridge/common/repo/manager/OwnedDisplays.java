package com.extbridge.common.repo.manager;

import java.util.*;

/** Authoritative per-process ownership. Active IDs survive delayed remove events.
 * Retired IDs remain quarantined until callback or a complete post-release snapshot proves absence.
 */
public final class OwnedDisplays {
    private final Set<Integer> active = new HashSet<>(), retiring = new HashSet<>(), retired = new HashSet<>();
    private final Set<Integer> observedRemoval = new HashSet<>();
    private int pending;
    public synchronized void begin(){pending++;}
    public synchronized void finish(int id){
        if(pending<=0)throw new IllegalStateException("creation not begun");
        if(id>0){active.add(id);retired.remove(id);retiring.remove(id);observedRemoval.remove(id);}
        pending--;
    }
    public synchronized void retiring(int id){if(active.contains(id))retiring.add(id);}
    public synchronized void released(int id){
        active.remove(id);retiring.remove(id);
        if(id>0&&!observedRemoval.remove(id))retired.add(id);
    }
    public synchronized void removed(int id){
        if(active.contains(id)){if(retiring.contains(id))observedRemoval.add(id);}
        else retired.remove(id);
    }
    public synchronized void reconcileVisible(Set<Integer> visible){
        retired.removeIf(id->!visible.contains(id));
    }
    public synchronized boolean contains(int id){return active.contains(id)||retired.contains(id);}
    public synchronized boolean pending(){return pending!=0;}
    public synchronized int[] ids(){
        Set<Integer> combined=new HashSet<>(active);combined.addAll(retired);
        return combined.stream().mapToInt(Integer::intValue).sorted().toArray();
    }
}
