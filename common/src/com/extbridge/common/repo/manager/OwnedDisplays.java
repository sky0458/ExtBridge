package com.extbridge.common.repo.manager;

import java.util.HashSet;
import java.util.Set;

/** Retired IDs remain quarantined until a remove callback confirms destruction.
 * Pending creation is conservative: unknown candidates cannot be accepted in that interval.
 */
public final class OwnedDisplays {
    private final Set<Integer> owned = new HashSet<>();
    private int pending;
    public synchronized void begin() { pending++; }
    public synchronized void finish(int id) {
        if (pending <= 0) throw new IllegalStateException("creation not begun");
        if (id > 0) owned.add(id);
        pending--;
    }
    public synchronized void removed(int id) { owned.remove(id); }
    public synchronized boolean contains(int id) { return owned.contains(id); }
    public synchronized boolean pending() { return pending != 0; }
    public synchronized int[] ids() { return owned.stream().mapToInt(Integer::intValue).sorted().toArray(); }
}
