package com.extbridge.helper.sky0458.repo.manager;

import android.os.IBinder;
import android.os.Parcel;
import static com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.getService;
import static com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.obtainInterfaceParcel;
import static com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository.sendCtlSocketCmdAsync;
import com.extbridge.helper.sky0458.model.*;
import java.util.*;
import android.graphics.*;
import android.hardware.HardwareBuffer;

/** Legacy v1 wire adapter; field order and return defaults retained. */
public final class LegacyGraphicsWireRepository {
    private LegacyGraphicsWireRepository(){}

    private static volatile Bitmap sCachedWpBitmap;

    private static volatile boolean sHwBufSnapshotBlocked = false;

    public static Bitmap getWallpaperBitmap(boolean force) {
        if (!force && sCachedWpBitmap != null && !sCachedWpBitmap.isRecycled()) {
            return sCachedWpBitmap;
        }
        IBinder b = getService();
        if (b == null) return sCachedWpBitmap;
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        try {
            d.writeInt(force ? 1 : 0);
            if (b.transact(22, d, r, 0)) {
                byte[] bytes = r.createByteArray();
                if (bytes != null && bytes.length > 0) {
                    Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                    if (bmp != null) {
                        sCachedWpBitmap = bmp;
                        return bmp;
                    }
                }
            }
        } catch (Throwable ignored) {
        } finally {
            d.recycle();
            r.recycle();
        }
        return sCachedWpBitmap;
    }

    public static <T extends LegacySnapshotRecord<Bitmap, Rect>> T captureTaskSnapshot(int taskId, String pkg, boolean live, java.util.function.Supplier<T> factory) {
        if (!sHwBufSnapshotBlocked) {
            T hw = captureTaskSnapshotInternal(taskId, pkg, live, false, factory);
            if (hw != null) return hw;
        }
        return captureTaskSnapshotInternal(taskId, pkg, live, true, factory);
    }

    private static <T extends LegacySnapshotRecord<Bitmap, Rect>> T captureTaskSnapshotInternal(int taskId, String pkg, boolean live, boolean forceJpeg, java.util.function.Supplier<T> factory) {
        IBinder b = getService();
        if (b == null) return factory.get();
        Parcel d = obtainInterfaceParcel();
        Parcel r = Parcel.obtain();
        HardwareBuffer hb = null;
        try {
            int flags = (live ? 1 : 0) | (forceJpeg ? 2 : 0);
            d.writeInt(taskId);
            d.writeString(pkg != null ? pkg : "");
            d.writeInt(flags);
            if (!b.transact(44, d, r, 0) || r.dataAvail() < 4) {
                if (!forceJpeg) {
                    sHwBufSnapshotBlocked = true;
                    return null;
                }
                return factory.get();
            }
            T out = factory.get();
            int hasBounds = r.readInt();
            if (hasBounds == 1 && r.dataAvail() >= 16) {
                out.bounds = new Rect(r.readInt(), r.readInt(), r.readInt(), r.readInt());
            }
            if (r.dataAvail() < 4) return out;
            int snapType = r.readInt();
            if (snapType == 1) {
                int csOrd = r.readInt();
                hb = HardwareBuffer.CREATOR.createFromParcel(r);
                if (hb != null && !hb.isClosed() && hb.getWidth() > 0 && hb.getHeight() > 0) {
                    ColorSpace.Named[] names = ColorSpace.Named.values();
                    ColorSpace cs = ColorSpace.get(
                            (csOrd >= 0 && csOrd < names.length) ? names[csOrd] : ColorSpace.Named.SRGB);
                    Bitmap bmp = Bitmap.wrapHardwareBuffer(hb, cs);
                    if (bmp != null) {
                        out.bitmap = bmp;
                        out.ownBitmap = true;
                        return out;
                    }
                }
                if (!forceJpeg) {
                    sHwBufSnapshotBlocked = true;
                    return null;
                }
            } else if (snapType == 2) {
                byte[] bytes = r.createByteArray();
                if (bytes != null && bytes.length > 0) {
                    Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                    if (bmp != null) {
                        out.bitmap = bmp;
                        out.ownBitmap = true;
                    }
                }
            }
            return out;
        } catch (Throwable t) {
            if (!forceJpeg) {
                sHwBufSnapshotBlocked = true;
                return null;
            }
            return factory.get();
        } finally {
            if (hb != null && !hb.isClosed()) {
                try { hb.close(); } catch (Throwable ignored) {}
            }
            d.recycle();
            r.recycle();
        }
    }
}
