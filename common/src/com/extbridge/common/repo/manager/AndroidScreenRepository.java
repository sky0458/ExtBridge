package com.extbridge.common.repo.manager;

import android.hardware.display.DisplayManager;
import android.util.DisplayMetrics;
import android.view.Display;
import android.graphics.Point;
import com.extbridge.common.model.Screen;
import com.extbridge.common.repo.ScreenRepository;
import java.util.*;

/** Public presentation category + legacy type hint. Never assumes that a virtual display is owned. */
public final class AndroidScreenRepository implements ScreenRepository {
    private final DisplayManager manager;
    private final OwnedDisplays owned;
    private final int localId;
    public AndroidScreenRepository(DisplayManager manager, OwnedDisplays owned, int localId) {
        this.manager = manager;
        this.owned = owned;
        this.localId = localId;
    }
    @Override public List<Screen> snapshot() {
        if (manager == null) return Collections.emptyList();
        Map<Integer, Display> all = new TreeMap<>();
        Set<Integer> presentation = new HashSet<>();
        try {
            for (Display d : manager.getDisplays()) all.put(d.getDisplayId(), d);
            for (Display d : manager.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)) {
                all.put(d.getDisplayId(), d);
                presentation.add(d.getDisplayId());
            }
        } catch (RuntimeException denied) { return Collections.emptyList(); }
        owned.reconcileVisible(all.keySet());
        List<Screen> out = new ArrayList<>();
        for (Display d : all.values()) {
            try {
                int id = d.getDisplayId();
                if (id == Display.DEFAULT_DISPLAY || id == localId) continue;
                String name = d.getName();
                // Names are only a quarantine signal during cross-process discovery/restart.
                boolean suspect = name != null && (name.startsWith("ExtBridgeSky0458-")
                        || name.equals("RedmiKPad-Extended") || name.equals("RedmiKPad-MirrorSide"));
                Point logical = new Point();
                d.getRealSize(logical);
                DisplayMetrics metrics = new DisplayMetrics();
                d.getRealMetrics(metrics);
                String identity = identity(d);
                out.add(new Screen(id, name, identity, d.isValid(), presentation.contains(id),
                        legacyType(d), owned.contains(id), owned.pending() || suspect,
                        logical.x, logical.y, d.getRotation(), metrics.densityDpi,
                        d.getRefreshRate(), 0,d.getState(),d.getFlags()));
            } catch (RuntimeException inaccessible) { /* inaccessible: never target */ }
        }
        return out;
    }
    public static boolean matchesLegacy(Display d, Screen target) {
        return d!=null && target!=null && d.isValid() && d.getDisplayId()==target.id
                && legacyType(d)==2 && (d.getState()==Display.STATE_UNKNOWN||d.getState()==Display.STATE_ON)
                && target.identity.equals(identity(d));
    }
    private static int legacyType(Display d) {
        try { return (Integer) Display.class.getMethod("getType").invoke(d); }
        catch (ReflectiveOperationException | RuntimeException ignored) { return -1; }
    }
    private static String identity(Display d) {
        try { return String.valueOf(Display.class.getMethod("getUniqueId").invoke(d)); }
        catch (ReflectiveOperationException | RuntimeException ignored) {
            // The remove callback still invalidates generation even if IDs are reused.
            return "visible:" + d.getName();
        }
    }
}
