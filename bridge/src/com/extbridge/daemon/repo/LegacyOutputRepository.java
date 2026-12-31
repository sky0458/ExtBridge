package com.extbridge.daemon.repo;
/** Typed compatibility boundary to the old privileged engine. No Android objects. */
public interface LegacyOutputRepository {
    int activeId();
    boolean suspended();
    int[] ownedIds();
    boolean selectionAllowed();
    void requestSelectedLegacy();
    void suspendLegacy();
}
