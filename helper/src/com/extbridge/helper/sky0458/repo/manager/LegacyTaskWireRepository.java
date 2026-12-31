package com.extbridge.helper.sky0458.repo.manager;

import android.os.IBinder;
import android.os.Parcel;
import static com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.getService;
import static com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.obtainInterfaceParcel;
import static com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.sendCtlSocketCmdAsync;
import com.extbridge.helper.sky0458.model.*;
import java.util.*;

/** Legacy v1 wire adapter; field order and return defaults retained. */
public final class LegacyTaskWireRepository {
    private LegacyTaskWireRepository(){}

    public static void relaunchLauncher() { LegacyWireTransport.simpleOneWay(12); }

    public static boolean launchComponent(String pkg, String cls) {
        IBinder b = getService();
        if (b == null) return false;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeString(pkg);
            d.writeString(cls);
            return b.transact(20, d, r, 0) && r.dataAvail() >= 4 && r.readInt() == 1;
        } catch (Throwable ignored) {
            return false;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static <T extends LegacyTaskRecord> List<T> getTasks(java.util.function.Supplier<T> factory) {
        List<T> out = new ArrayList<>();
        IBinder b = getService();
        if (b == null) return out;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            if (b.transact(23, d, r, 0)) {
                int n = r.readInt();
                for (int i = 0; i < n && i < 20; i++) {
                    T te = factory.get();
                    te.taskId = r.readInt();
                    te.pkg = r.readString();
                    te.flags = r.readInt();
                    if (te.pkg != null && !te.pkg.isEmpty()) out.add(te);
                }
            }
        } catch (Throwable ignored) {
        } finally {
            d.recycle();
            r.recycle();
        }
        return out;
    }

    public static boolean switchToTask(int taskId, String pkg) {
        IBinder b = getService();
        if (b == null) return false;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(taskId);
            d.writeString(pkg);
            b.transact(24, d, r, 0);
            return r.readInt() == 1;
        } catch (Throwable ignored) {
            return false;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static boolean minimizeToExtHome(int taskId, String pkg) {
        IBinder b = getService();
        if (b == null) return false;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(taskId);
            d.writeString(pkg);
            b.transact(37, d, r, 0);
            return r.readInt() == 1;
        } catch (Throwable ignored) {
            return false;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static boolean removeTask(int taskId) {
        IBinder b = getService();
        if (b == null) return false;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(taskId);
            b.transact(25, d, r, 0);
            return r.readInt() == 1;
        } catch (Throwable ignored) {
            return false;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static int prepareAppLaunch(String pkg) {
        if (pkg == null || pkg.isEmpty()) return 0;
        IBinder b = getService();
        if (b == null) return 0;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeString(pkg);
            b.transact(30, d, r, 0);
            return r.readInt();
        } catch (Throwable ignored) {
            return 0;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static Map<String, Integer> getAllAppModes() {
        Map<String, Integer> map = new HashMap<>();
        IBinder b = getService();
        if (b == null) return map;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            b.transact(31, d, r, 0);
            String s = r.readString();
            if (s != null && !s.isEmpty()) {
                for (String item : s.split(";")) {
                    int eq = item.indexOf('=');
                    if (eq > 0 && eq < item.length() - 1) {
                        String pkg = item.substring(0, eq).trim();
                        int mode = Integer.parseInt(item.substring(eq + 1).trim());
                        if (!pkg.isEmpty() && mode >= 0 && mode <= 3) {
                            map.put(pkg, mode);
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        } finally {
            d.recycle();
            r.recycle();
        }
        return map;
    }

    public static boolean setAppMode(String pkg, int mode, boolean restart) {
        if (pkg == null || pkg.isEmpty()) return false;
        IBinder b = getService();
        if (b == null) return false;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeString(pkg);
            d.writeInt(mode);
            d.writeInt(restart ? 1 : 0);
            b.transact(32, d, r, 0);
            return r.readInt() == 1;
        } catch (Throwable ignored) {
            return false;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static boolean resetAllAppModes() {
        return LegacyWireTransport.simpleCall(33) == 1;
    }

    public static <T extends LegacySplitRecord> T splitActionDetailed(int action, int arg, String pkg, String cls, T value) {
        T res = value;
        IBinder b = getService();
        if (b == null) return res;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(action);
            d.writeInt(arg);
            d.writeString(pkg != null ? pkg : "");
            d.writeString(cls != null ? cls : "");
            if (b.transact(35, d, r, 0)) {
                res.ok = r.readInt() == 1;
                if (r.dataAvail() >= 8) {
                    res.splitActive = r.readInt() == 1;
                    res.ratioPct = r.readInt();
                    String s0 = r.readString();
                    String s1 = r.readString();
                    res.slot0Pkg = s0 != null ? s0 : "";
                    res.slot1Pkg = s1 != null ? s1 : "";
                }
            }
            return res;
        } catch (Throwable ignored) {
            return res;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static int toggleTaskFreeform(int taskId, String pkg, int enableFreeform) {
        IBinder b = getService();
        if (b == null) return -1;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(taskId);
            d.writeString(pkg != null ? pkg : "");
            d.writeInt(enableFreeform);
            b.transact(36, d, r, 0);
            return r.readInt();
        } catch (Throwable ignored) {
            return -1;
        } finally {
            d.recycle();
            r.recycle();
        }
    }
}
