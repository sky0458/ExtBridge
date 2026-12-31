package com.extbridge.helper.sky0458.repo.manager;

import android.os.IBinder;
import android.os.Parcel;
import static com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.getService;
import static com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.obtainInterfaceParcel;
import static com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.sendCtlSocketCmdAsync;
import com.extbridge.helper.sky0458.model.*;
import java.util.*;

/** Legacy v1 wire adapter; field order and return defaults retained. */
public final class LegacyDisplayWireRepository {
    private LegacyDisplayWireRepository(){}

    public static void rebuild() { LegacyWireTransport.simpleOneWay(21); }

    public static <T extends LegacyApplyRecord> T applyConfigDetailed(int w, int h, int dpi, float fps, int physModeId, int rot, T value) {
        T res = value;
        IBinder b = getService();
        if (b == null) return res;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(w);
            d.writeInt(h);
            d.writeInt(dpi);
            d.writeInt(Math.round(fps * 100f));
            d.writeInt(physModeId);
            d.writeInt(rot);
            b.transact(16, d, r, 0);
            res.ok = r.readInt() == 1;
            if (r.dataAvail() >= 16) {
                res.physResult = r.readInt();
                res.physW = r.readInt();
                res.physH = r.readInt();
                res.physFps = r.readInt() / 100f;
            }
            return res;
        } catch (Throwable t) {
            return res;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static int setMirrorMode(int mode) {
        IBinder b = getService();
        if (b == null) return -1;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(mode);
            b.transact(28, d, r, 0);
            return r.readInt();
        } catch (Throwable ignored) {
            return -1;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static int setFullscreenPolicy(int enable) {
        IBinder b = getService();
        if (b == null) return -1;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(enable);
            b.transact(29, d, r, 0);
            return r.readInt();
        } catch (Throwable ignored) {
            return -1;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static int setRotation(int rot) {
        IBinder b = getService();
        if (b == null) return -1;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(rot);
            b.transact(34, d, r, 0);
            return r.readInt();
        } catch (Throwable ignored) {
            return -1;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static int setMirrorSideMode(int mode) {
        IBinder b = getService();
        if (b == null) return -1;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(mode);
            b.transact(38, d, r, 0);
            return r.readInt();
        } catch (Throwable ignored) {
            return -1;
        } finally {
            d.recycle();
            r.recycle();
        }
    }
}
