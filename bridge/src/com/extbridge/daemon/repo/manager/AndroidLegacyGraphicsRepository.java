package com.extbridge.daemon.repo.manager;
import android.graphics.Bitmap;
import android.graphics.ColorSpace;
import android.graphics.Rect;
import android.hardware.HardwareBuffer;
import com.extbridge.daemon.model.LegacySnapshotSink;
import com.extbridge.daemon.repo.LegacyGraphicsCommands;
import java.io.ByteArrayOutputStream;

/** Original snapshot resource ownership and serialization sequence, behind a synchronous typed sink. */
public final class AndroidLegacyGraphicsRepository implements LegacyGraphicsCommands<HardwareBuffer> {
    public interface Access {
        boolean isValidPackageName(String pkg);
        int findTaskIdForPkg(String pkg);
        boolean isTaskAllowedForExtControl(int tid,String pkg,boolean blockDisplay0Settings);
        Rect getTaskBounds(int tid);
        Object invokeTaskSnapshotRaw(int tid,boolean live);
        byte[] getWallpaperBytes(boolean force);
    }
    private final Access access;
    public AndroidLegacyGraphicsRepository(Access access){this.access=access;}
    public byte[] wallpaper(boolean force){return access.getWallpaperBytes(force);}
    public void snapshot(int reqTid,String pkg,int modeFlag,LegacySnapshotSink<HardwareBuffer> reply) {
        String validPkg = access.isValidPackageName(pkg) ? pkg : null;
        int tid = reqTid > 0 ? reqTid : access.findTaskIdForPkg(validPkg);
        if (tid > 0 && !access.isTaskAllowedForExtControl(tid, validPkg, true)) {
            tid = -1;
        }
        Rect bounds = (tid > 0) ? access.getTaskBounds(tid) : null;
        if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
            reply.writeInt(1);
            reply.writeInt(bounds.left);
            reply.writeInt(bounds.top);
            reply.writeInt(bounds.right);
            reply.writeInt(bounds.bottom);
        } else {
            reply.writeInt(0);
        }
        if (tid <= 0) {
            reply.writeInt(0);
            return;
        }
        boolean live = (modeFlag & 1) != 0;
        boolean forceJpeg = (modeFlag & 2) != 0;
        HardwareBuffer hb = null;
        Bitmap hwBmp = null;
        Bitmap swBmp = null;
        try {
            Object snap = access.invokeTaskSnapshotRaw(tid, live);
            if (snap == null) {
                reply.writeInt(0);
                return;
            }
            try {
                hb = (HardwareBuffer) snap.getClass().getMethod("getHardwareBuffer").invoke(snap);
            } catch (Throwable ignored) {}
            if (hb == null || hb.isClosed() || hb.getWidth() <= 0 || hb.getHeight() <= 0) {
                reply.writeInt(0);
                return;
            }
            ColorSpace cs = null;
            try {
                cs = (ColorSpace) snap.getClass().getMethod("getColorSpace").invoke(snap);
            } catch (Throwable ignored) {}

            if (!forceJpeg) {
                int csOrdinal = ColorSpace.Named.SRGB.ordinal();
                if (cs != null && cs.getId() >= 0 && cs.getId() < ColorSpace.Named.values().length) {
                    csOrdinal = cs.getId();
                }
                reply.writeInt(1);
                reply.writeInt(csOrdinal);
                reply.writeHardwareBuffer(hb);
                return;
            }

            hwBmp = Bitmap.wrapHardwareBuffer(hb, cs != null ? cs : ColorSpace.get(ColorSpace.Named.SRGB));
            if (hwBmp == null) {
                reply.writeInt(0);
                return;
            }
            swBmp = hwBmp.copy(Bitmap.Config.ARGB_8888, false);
            if (swBmp == null) {
                reply.writeInt(0);
                return;
            }
            int w = swBmp.getWidth();
            int h = swBmp.getHeight();
            if (Math.max(w, h) > 600) {
                float sc = 600f / Math.max(w, h);
                Bitmap scaled = Bitmap.createScaledBitmap(swBmp,
                        Math.max(1, Math.round(w * sc)), Math.max(1, Math.round(h * sc)), true);
                if (scaled != swBmp) {
                    swBmp.recycle();
                    swBmp = scaled;
                }
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream(32768);
            swBmp.compress(Bitmap.CompressFormat.JPEG, 78, baos);
            byte[] jpeg = baos.toByteArray();
            reply.writeInt(2);
            reply.writeByteArray(jpeg);
        } catch (Throwable t) {
            reply.writeInt(0);
        } finally {
            if (swBmp != null && !swBmp.isRecycled()) {
                try { swBmp.recycle(); } catch (Throwable ignored) {}
            }
            if (hwBmp != null && !hwBmp.isRecycled()) {
                try { hwBmp.recycle(); } catch (Throwable ignored) {}
            }
            if (hb != null && !hb.isClosed()) {
                try { hb.close(); } catch (Throwable ignored) {}
            }
        }
    }
}
