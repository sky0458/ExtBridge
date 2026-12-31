package com.extbridge.daemon.repo.manager;
import java.lang.reflect.Method;
import java.util.function.Supplier;
/** Owns memoized snapshot-manager observation and API-specific reflective fallback. */
public final class AndroidTaskSnapshotRepository {
    private final Supplier<Object> atm;
    private volatile Object sTaskSnapshotMgr;
    private volatile boolean sTaskSnapshotMgrChecked;
    public AndroidTaskSnapshotRepository(Supplier<Object> atm){this.atm=atm;}
    private Object getTaskSnapshotManager() {
        if (sTaskSnapshotMgr != null) return sTaskSnapshotMgr;
        if (sTaskSnapshotMgrChecked || atm.get() == null) return null;
        sTaskSnapshotMgrChecked = true;
        try {
            Method m = atm.get().getClass().getMethod("getTaskSnapshotManager");
            sTaskSnapshotMgr = m.invoke(atm.get());
        } catch (Throwable ignored) {}
        return sTaskSnapshotMgr;
    }

    private Object invokeSnapshotOnTarget(Object target, int tid, boolean live) {
        if (target == null || tid <= 0) return null;
        if (live) {
            try {
                for (Method m : target.getClass().getMethods()) {
                    if (!m.getName().equals("takeTaskSnapshot")) continue;
                    Class<?>[] pt = m.getParameterTypes();
                    if (pt.length == 4 && pt[0] == int.class && pt[1] == boolean.class
                            && pt[2] == boolean.class && pt[3] == boolean.class) {
                        Object s = m.invoke(target, tid, true, true, false);
                        if (s != null) return s;
                    } else if (pt.length == 3 && pt[0] == int.class && pt[1] == boolean.class && pt[2] == boolean.class) {
                        Object s = m.invoke(target, tid, true, true);
                        if (s != null) return s;
                    } else if (pt.length == 2 && pt[0] == int.class && pt[1] == boolean.class) {
                        Object s = m.invoke(target, tid, true);
                        if (s != null) return s;
                    }
                }
            } catch (Throwable ignored) {}
        }
        try {
            for (Method m : target.getClass().getMethods()) {
                if (!m.getName().equals("getTaskSnapshot")) continue;
                Class<?>[] pt = m.getParameterTypes();
                if (pt.length == 3 && pt[0] == int.class && pt[1] == long.class && pt[2] == int.class) {
                    // Android 17 ITaskSnapshotManager.getTaskSnapshot(taskId, latestCaptureTime=0, RESOLUTION_ANY=3)
                    Object s = m.invoke(target, tid, 0L, 3);
                    if (s != null) return s;
                } else if (pt.length == 2 && pt[0] == int.class && pt[1] == boolean.class) {
                    Object s = m.invoke(target, tid, true);
                    if (s != null) return s;
                } else if (pt.length == 3 && pt[0] == int.class && pt[1] == boolean.class && pt[2] == boolean.class) {
                    Object s = m.invoke(target, tid, true, live);
                    if (s != null) return s;
                } else if (pt.length == 3 && pt[0] == int.class && pt[1] == boolean.class && pt[2] == int.class) {
                    Object s = m.invoke(target, tid, true, 3);
                    if (s != null) return s;
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    public Object snapshot(int tid, boolean live) {
        if (tid <= 0 || atm.get() == null) return null;
        Object mgr = getTaskSnapshotManager();
        if (mgr != null) {
            Object snap = invokeSnapshotOnTarget(mgr, tid, live);
            if (snap != null) return snap;
        }
        return invokeSnapshotOnTarget(atm.get(), tid, live);
    }
}
