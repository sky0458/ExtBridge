package com.extbridge.helper.sky0458.repo.manager;

import android.os.IBinder;
import android.os.Parcel;
import static com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.getService;
import static com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.obtainInterfaceParcel;
import static com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.sendCtlSocketCmdAsync;
import com.extbridge.helper.sky0458.model.*;
import java.util.*;

/** Legacy v1 wire adapter; field order and return defaults retained. */
public final class LegacyInputWireRepository {
    private LegacyInputWireRepository(){}

    public static int toggleInput() {
        return LegacyWireTransport.simpleCall(10);
    }

    public static int setInputMode(int mode) {
        IBinder b = getService();
        if (b == null) return -1;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(mode);
            b.transact(19, d, r, 0);
            return r.readInt();
        } catch (Throwable t) {
            return -1;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static void sendBack() { LegacyWireTransport.simpleOneWay(11); }

    public static void sendHome() { LegacyWireTransport.simpleOneWay(13); }

    public static int[] sendMouse(int actionType, float a1, float a2) {
        IBinder b = getService();
        if (b == null) return null;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(actionType);
            d.writeFloat(a1);
            d.writeFloat(a2);
            if (!b.transact(17, d, r, 0) || r.dataAvail() < 8) return null;
            int cx = r.readInt();
            int cy = r.readInt();
            int inj = r.dataAvail() >= 4 ? r.readInt() : 1;
            return new int[]{cx, cy, inj};
        } catch (Throwable t) {
            return null;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static void sendKey(int keyCode, int metaState) {
        IBinder b = getService();
        if (b == null) return;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(0);
            d.writeInt(keyCode);
            d.writeInt(metaState);
            d.writeString(null);
            b.transact(18, d, r, 0);
        } catch (Throwable ignored) {
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static void sendAscii(String txt) {
        IBinder b = getService();
        if (b == null) return;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(1);
            d.writeInt(0);
            d.writeInt(0);
            d.writeString(txt);
            b.transact(18, d, r, 0);
        } catch (Throwable ignored) {
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static void sendPaste(boolean useCtrlV) {
        IBinder b = getService();
        if (b == null) return;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(2);
            d.writeInt(useCtrlV ? 1 : 0);
            d.writeInt(0);
            d.writeString(null);
            b.transact(18, d, r, 0);
        } catch (Throwable ignored) {
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static void sendSideTouch(int actionMasked, float sx, float sy) {
        IBinder b = getService();
        if (b == null) return;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(actionMasked);
            d.writeFloat(sx);
            d.writeFloat(sy);
            b.transact(41, d, r, 0);
        } catch (Throwable ignored) {
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static int[] sendCapturedMirrorMouse(int actionType, float a1, float a2, float a3) {
        IBinder b = getService();
        if (b == null) return new int[]{0, 0, 0};
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(actionType);
            d.writeFloat(a1);
            d.writeFloat(a2);
            d.writeFloat(a3);
            if (b.transact(42, d, r, 0)) {
                return new int[]{r.readInt(), r.readInt(), r.readInt()};
            }
        } catch (Throwable ignored) {
        } finally {
            d.recycle();
            r.recycle();
        }
        return new int[]{0, 0, 0};
    }

    public static int[] notifyMirrorEdgeHover(float px, float py) {
        IBinder b = getService();
        if (b == null) return new int[]{0, 0, 0};
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeFloat(px);
            d.writeFloat(py);
            if (b.transact(43, d, r, 0)) {
                return new int[]{r.readInt(), r.readInt(), r.readInt()};
            }
        } catch (Throwable ignored) {
        } finally {
            d.recycle();
            r.recycle();
        }
        return new int[]{0, 0, 0};
    }
}
