package com.extbridge.helper.sky0458.repo.manager;

import android.os.IBinder;
import android.os.Parcel;
import static com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.getService;
import static com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.obtainInterfaceParcel;
import static com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.sendCtlSocketCmdAsync;
import com.extbridge.helper.sky0458.model.*;
import java.util.*;

/** Legacy v1 wire adapter; field order and return defaults retained. */
public final class LegacyWireTransport {
    private LegacyWireTransport(){}

    static int simpleCall(int code) {
        IBinder b = getService();
        if (b == null) return -1;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            b.transact(code, d, r, 0);
            return r.readInt();
        } catch (Throwable t) {
            return -1;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    static void simpleOneWay(int code) {
        IBinder b = getService();
        if (b == null) return;
        Parcel d = obtainInterfaceParcel();
        try {
            b.transact(code, d, null, IBinder.FLAG_ONEWAY);
        } catch (Throwable ignored) {
        } finally {
            d.recycle();
        }
    }
}
