package com.extbridge.helper.sky0458.repo.manager;

import android.os.IBinder;
import android.os.Parcel;
import static com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.getService;
import static com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.obtainInterfaceParcel;
import static com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.sendCtlSocketCmdAsync;
import com.extbridge.helper.sky0458.model.*;
import java.util.*;

/** Legacy v1 wire adapter; field order and return defaults retained. */
public final class LegacySystemWireRepository {
    private LegacySystemWireRepository(){}

    public static <T extends LegacySystemRecord> T getSysStatus(T value) {
        T st = value;
        IBinder b = getService();
        if (b == null) return st;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            if (b.transact(26, d, r, 0)) {
                st.valid = true;
                st.wifiOn = r.readInt() == 1;
                String ws = r.readString();
                st.wifiSsid = ws != null ? ws : "";
                st.btOn = r.readInt() == 1;
                String bn = r.readString();
                st.btName = bn != null ? bn : "";
                st.airplaneOn = r.readInt() == 1;
                st.powerSaveOn = r.readInt() == 1;
                st.screenDimmed = (r.dataAvail() >= 4) && (r.readInt() == 1);
            }
        } catch (Throwable ignored) {
        } finally {
            d.recycle();
            r.recycle();
        }
        return st;
    }

    public static boolean execSysAction(int act, int arg, String str) {
        IBinder b = getService();
        if (b == null) return false;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(act);
            d.writeInt(arg);
            d.writeString(str);
            b.transact(27, d, r, 0);
            return r.readInt() == 1;
        } catch (Throwable ignored) {
            return false;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    public static <T extends LegacyTelemetryRecord> T getMirrorTelemetry(T value) {
        T mt = value;
        IBinder b = getService();
        if (b == null) return mt;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            if (b.transact(39, d, r, 0)) {
                mt.valid = true;
                String ar = r.readString();
                String ad = r.readString();
                String mp = r.readString();
                int ms = r.readInt();
                String ttl = r.readString();
                String sub = r.readString();
                String cal = r.readString();
                String bat = r.readString();
                String wif = r.readString();
                if (ar != null && !ar.isEmpty()) mt.audioRoute = ar;
                if (ad != null) mt.audioDetail = ad;
                if (mp != null) mt.mediaPkg = mp;
                mt.mediaState = ms;
                if (ttl != null) mt.mediaTitle = ttl;
                if (sub != null) mt.mediaSubtitle = sub;
                if (cal != null) mt.calendarText = cal;
                if (bat != null) mt.battDetail = bat;
                if (wif != null) mt.wifiDetail = wif;
            }
        } catch (Throwable ignored) {
        } finally {
            d.recycle();
            r.recycle();
        }
        return mt;
    }

    public static boolean ensureAppWidgetPermission() {
        return LegacyWireTransport.simpleCall(40) == 1;
    }

    public static void shutdownDaemon(android.content.Context ctx) {
        sendCtlSocketCmdAsync("SHUTDOWN");
        IBinder b = getService();
        if (b != null) {
            Parcel d = obtainInterfaceParcel();
            Parcel r = Parcel.obtain();
            try {
                b.transact(99, d, r, 0);
            } catch (Throwable ignored) {
            } finally {
                d.recycle();
                r.recycle();
            }
        }
        com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.clear(b);
    }
}
