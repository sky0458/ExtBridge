package com.extbridge.daemon.controller;

import android.hardware.display.DisplayManager;
import android.os.Handler;
import com.extbridge.common.service.DisplaySessionService;
import java.util.function.IntConsumer;

/** Listener is registered before snapshot. Legacy listener overload works on API 30+.
 * Polling remains a watchdog and observes refresh-rate-only changes on API 36+.
 */
public final class DisplayEvents implements DisplayManager.DisplayListener, AutoCloseable {
    private final DisplayManager dm;
    private final DisplaySessionService service;
    private final IntConsumer removed;
    private final Runnable changed;
    private boolean registered;

    public DisplayEvents(DisplayManager dm, DisplaySessionService service,
                         IntConsumer removed, Runnable changed) {
        this.dm=dm; this.service=service; this.removed=removed; this.changed=changed;
    }
    public void start(Handler handler) {
        if (!registered) { dm.registerDisplayListener(this, handler); registered = true; }
    }
    @Override public void onDisplayAdded(int id) { changed.run(); }
    @Override public void onDisplayRemoved(int id) {
        service.removed(id);
        removed.accept(id);
        changed.run();
    }
    @Override public void onDisplayChanged(int id) { changed.run(); }
    @Override public void close() {
        if (registered) { dm.unregisterDisplayListener(this); registered = false; }
    }
}
