package com.extbridge.common.domain;

import com.extbridge.common.repo.ScreenRepository;
import com.extbridge.common.model.Screen;
import java.util.*;

public final class DisplayCatalog {
    private final ScreenRepository source;
    private Map<Integer, Screen> current = new TreeMap<>();
    private long serial;
    private int selected = -1;
    private long selectedGeneration;
    private boolean explicitRequired;

    public DisplayCatalog(ScreenRepository source) { this.source = Objects.requireNonNull(source); }

    public synchronized List<Screen> refresh() {
        Map<Integer, Screen> next = new TreeMap<>();
        for (Screen raw : source.snapshot()) {
            if (!raw.candidate()) continue;
            Screen previous = current.get(raw.id);
            long generation = raw.sameInstance(previous) ? previous.generation : ++serial;
            next.put(raw.id, raw.withGeneration(generation));
        }
        current = next;
        if (selected > 0 && !matches(selected, selectedGeneration)) {
            selected = -1;
            selectedGeneration = 0;
            explicitRequired = true;
        }
        if (current.size() > 1) explicitRequired = true;
        return list();
    }

    public synchronized void removed(int id) {
        current.remove(id);
        if (selected == id) {
            selected = -1;
            selectedGeneration = 0;
            explicitRequired = true;
        }
    }

    public synchronized List<Screen> list() {
        return Collections.unmodifiableList(new ArrayList<>(current.values()));
    }

    public synchronized boolean matches(int id, long generation) {
        Screen item = current.get(id);
        return item != null && item.generation == generation;
    }

    public synchronized boolean select(int id, long generation) {
        Screen item = current.get(id);
        if (!matches(id, generation) || !item.legacyEligible()) return false;
        selected = id;
        selectedGeneration = generation;
        explicitRequired = true;
        return true;
    }

    public synchronized Screen legacyTarget() {
        if (selected > 0 && matches(selected, selectedGeneration)) {
            Screen selectedScreen=current.get(selected);
            return selectedScreen.legacyEligible()?selectedScreen:null;
        }
        if (explicitRequired || current.size() != 1) return null;
        Screen only = current.values().iterator().next();
        if (!only.legacyEligible()) return null;
        selected = only.id;
        selectedGeneration = only.generation;
        return only;
    }

    /** Keep legacy idle until explicit re-selection; never silently jump to another display. */
    public synchronized void suspend() {
        selected = -1;
        selectedGeneration = 0;
        explicitRequired = true;
    }
}
