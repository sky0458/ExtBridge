package com.extbridge.common.service;

import com.extbridge.common.domain.DisplayCatalog;
import com.extbridge.common.model.Screen;
import java.util.List;

/** Caller owns the lifecycle/thread. Pure selection never performs privileged attachment. */
public final class DisplaySessionService {
    private final DisplayCatalog catalog;
    public DisplaySessionService(DisplayCatalog catalog) { this.catalog = catalog; }
    public List<Screen> refresh() { return catalog.refresh(); }
    public List<Screen> list() { return catalog.list(); }
    public void removed(int id) { catalog.removed(id); }
    public Screen legacyTarget() { return catalog.legacyTarget(); }
    public boolean selectLegacy(int id, long generation) { return catalog.select(id, generation); }
    public boolean matches(int id,long generation) { return catalog.matches(id,generation); }
    public void suspend() { catalog.suspend(); }
}
