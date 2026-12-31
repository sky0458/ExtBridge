package com.extbridge.daemon.repo.manager;
import android.graphics.SurfaceTexture;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.RectF;
import android.hardware.display.VirtualDisplay;
import android.hardware.display.DisplayManager;
import android.os.Build;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.function.Consumer;
import android.view.Surface;
import com.extbridge.common.repo.manager.VirtualDisplayResources;

/** Single owner for all legacy projection handles.
 * Existing display-lock and registry lease policy remains in the caller; the
 * owner preserves every original best-effort release and partial-failure path.
 * Transition accessors are intentionally narrow; attach algorithms migrate separately. */
public final class AndroidProjectionResources {
    private final VirtualDisplayResources virtuals;
    public AndroidProjectionResources(VirtualDisplayResources virtuals){this.virtuals=virtuals;}
    private volatile VirtualDisplay sVd;
    private volatile Object sBbq;
    private volatile Surface sSurf;
    private volatile SurfaceTexture sSt;
    private volatile Object sRootSc;
    private volatile Object sBgSc;
    private volatile Object sScaleSc;
    private volatile Object sMirrorSc;
    private volatile VirtualDisplay sSideVd;
    private volatile Object sSideBbq;
    private volatile Surface sSideSurf;
    private volatile Object sSideMirSc;
    private volatile Object sMir0WrapSc;
    private volatile Object sMir0BgSc;
    private volatile Object sMir0Sc;
    private volatile Object sMirCursorWrapSc;
    private volatile Object sMirCursorSc;
    private volatile Object sMirCursorBbq;
    private volatile Surface sMirCursorSurf;

    public VirtualDisplay getVd(){return sVd;}
    public void setVd(VirtualDisplay value){sVd=value;}
    public Object getBbq(){return sBbq;}
    public void setBbq(Object value){sBbq=value;}
    public Surface getSurf(){return sSurf;}
    public void setSurf(Surface value){sSurf=value;}
    public SurfaceTexture getSt(){return sSt;}
    public void setSt(SurfaceTexture value){sSt=value;}
    public Object getRootSc(){return sRootSc;}
    public void setRootSc(Object value){sRootSc=value;}
    public Object getBgSc(){return sBgSc;}
    public void setBgSc(Object value){sBgSc=value;}
    public Object getScaleSc(){return sScaleSc;}
    public void setScaleSc(Object value){sScaleSc=value;}
    public Object getMirrorSc(){return sMirrorSc;}
    public void setMirrorSc(Object value){sMirrorSc=value;}
    public VirtualDisplay getSideVd(){return sSideVd;}
    public void setSideVd(VirtualDisplay value){sSideVd=value;}
    public Object getSideBbq(){return sSideBbq;}
    public void setSideBbq(Object value){sSideBbq=value;}
    public Surface getSideSurf(){return sSideSurf;}
    public void setSideSurf(Surface value){sSideSurf=value;}
    public Object getSideMirSc(){return sSideMirSc;}
    public void setSideMirSc(Object value){sSideMirSc=value;}
    public Object getMir0WrapSc(){return sMir0WrapSc;}
    public void setMir0WrapSc(Object value){sMir0WrapSc=value;}
    public Object getMir0BgSc(){return sMir0BgSc;}
    public void setMir0BgSc(Object value){sMir0BgSc=value;}
    public Object getMir0Sc(){return sMir0Sc;}
    public void setMir0Sc(Object value){sMir0Sc=value;}
    public Object getMirCursorWrapSc(){return sMirCursorWrapSc;}
    public void setMirCursorWrapSc(Object value){sMirCursorWrapSc=value;}
    public Object getMirCursorSc(){return sMirCursorSc;}
    public void setMirCursorSc(Object value){sMirCursorSc=value;}
    public Object getMirCursorBbq(){return sMirCursorBbq;}
    public void setMirCursorBbq(Object value){sMirCursorBbq=value;}
    public Surface getMirCursorSurf(){return sMirCursorSurf;}
    public void setMirCursorSurf(Surface value){sMirCursorSurf=value;}

    public void releaseDesktop(int id){
        try{if(sVd!=null){virtuals.release(sVd,id);sVd=null;}}catch(Throwable ignored){}
    }

    public void releaseSide(int id){
        try{if(sSideVd!=null){virtuals.release(sSideVd,id);sSideVd=null;}}catch(Throwable ignored){}
    }

    public void releaseQueues(){
        try {
            if (sBbq != null) {
                sBbq.getClass().getMethod("destroy").invoke(sBbq);
                sBbq = null;
            }
        } catch (Throwable ignored) {}
        try {
            if (sSideBbq != null) {
                sSideBbq.getClass().getMethod("destroy").invoke(sSideBbq);
                sSideBbq = null;
            }
        } catch (Throwable ignored) {}
        try {
            if (sMirCursorBbq != null) {
                sMirCursorBbq.getClass().getMethod("destroy").invoke(sMirCursorBbq);
                sMirCursorBbq = null;
            }
        } catch (Throwable ignored) {}
    }

    public void releaseSurfaces(){
        try {
            if (sSurf != null) { sSurf.release(); sSurf = null; }
        } catch (Throwable ignored) {}
        try {
            if (sSideSurf != null) { sSideSurf.release(); sSideSurf = null; }
        } catch (Throwable ignored) {}
        try {
            if (sMirCursorSurf != null) { sMirCursorSurf.release(); sMirCursorSurf = null; }
        } catch (Throwable ignored) {}
        try {
            if (sSt != null) { sSt.release(); sSt = null; }
        } catch (Throwable ignored) {}
    }

    public void releaseLayers(){
        Object tx = null;
        try {
            tx = AndroidSurfaceTransactions.newSurfaceTx();
            Object[] scs = new Object[]{sMirCursorSc, sMirCursorWrapSc, sMir0Sc, sMir0BgSc, sMir0WrapSc, sSideMirSc, sMirrorSc, sScaleSc, sBgSc, sRootSc};
            for (Object sc : scs) {
                if (sc != null) {
                    try { AndroidSurfaceTransactions.reparent(tx, sc, null); } catch (Throwable ignored) {}
                    try { AndroidSurfaceTransactions.remove(tx, sc); } catch (Throwable ignored) {}
                }
            }
            sMirCursorSc = null;
            sMirCursorWrapSc = null;
            sMir0Sc = null;
            sMir0BgSc = null;
            sMir0WrapSc = null;
            sSideMirSc = null;
            sMirrorSc = null;
            sScaleSc = null;
            sBgSc = null;
            sRootSc = null;
            if (AndroidSurfaceTransactions.hasApplySync()) {
                try { AndroidSurfaceTransactions.applySync(tx, true); } catch (Throwable ignored) { AndroidSurfaceTransactions.apply(tx); }
            } else {
                AndroidSurfaceTransactions.apply(tx);
            }
            for (Object sc : scs) {
                if (sc != null && AndroidSurfaceTransactions.hasRelease()) {
                    try { AndroidSurfaceTransactions.release(sc); } catch (Throwable ignored) {}
                }
            }
        } catch (Throwable ignored) {
        } finally {
            AndroidSurfaceTransactions.closeSurfaceTx(tx);
        }
    }


    public boolean prepareDesktopSurface(Class<?> scCls,Class<?> bCls,int width,int height,float fps,Consumer<String> renderMode) throws Exception {
        Object bRoot = bCls.getConstructor().newInstance();
        bCls.getMethod("setName", String.class).invoke(bRoot, "ExtRoot");
        bCls.getMethod("setContainerLayer").invoke(bRoot);
        bCls.getMethod("setHidden", boolean.class).invoke(bRoot, false);
        setRootSc(bCls.getMethod("build").invoke(bRoot));

        Object bBg = bCls.getConstructor().newInstance();
        bCls.getMethod("setName", String.class).invoke(bBg, "ExtBg");
        bCls.getMethod("setColorLayer").invoke(bBg);
        bCls.getMethod("setParent", scCls).invoke(bBg, getRootSc());
        bCls.getMethod("setHidden", boolean.class).invoke(bBg, false);
        setBgSc(bCls.getMethod("build").invoke(bBg));

        Object bScale = bCls.getConstructor().newInstance();
        bCls.getMethod("setName", String.class).invoke(bScale, "ExtScale");
        bCls.getMethod("setContainerLayer").invoke(bScale);
        bCls.getMethod("setParent", scCls).invoke(bScale, getRootSc());
        bCls.getMethod("setHidden", boolean.class).invoke(bScale, false);
        setScaleSc(bCls.getMethod("build").invoke(bScale));

        boolean bbqOk = false;
        try {
            Object bMir = bCls.getConstructor().newInstance();
            bCls.getMethod("setName", String.class).invoke(bMir, "ExtDisplay");
            bCls.getMethod("setBLASTLayer").invoke(bMir);
            bCls.getMethod("setParent", scCls).invoke(bMir, getScaleSc());
            bCls.getMethod("setHidden", boolean.class).invoke(bMir, false);
            setMirrorSc(bCls.getMethod("build").invoke(bMir));

            Class<?> bbqCls = Class.forName("android.graphics.BLASTBufferQueue");
            Constructor<?> bbqCtor = bbqCls.getConstructor(String.class, boolean.class);
            setBbq(bbqCtor.newInstance("ExtBBQ", true));
            bbqCls.getMethod("update", scCls, int.class, int.class, int.class).invoke(getBbq(), getMirrorSc(), width, height, 1);
            setSurf((Surface) bbqCls.getMethod("createSurface").invoke(getBbq()));
            bbqOk = (getSurf() != null);
            renderMode.accept("BBQ");
        } catch (Throwable t) {
            t.printStackTrace();
            if (getMirrorSc() != null) {
                try {
                    Object txErr = AndroidSurfaceTransactions.newSurfaceTx();
                    try { AndroidSurfaceTransactions.remove(txErr, getMirrorSc()); AndroidSurfaceTransactions.apply(txErr); } finally { AndroidSurfaceTransactions.closeSurfaceTx(txErr); }
                    AndroidSurfaceTransactions.release(getMirrorSc());
                } catch (Throwable ignored) {}
                setMirrorSc(null);
            }
            renderMode.accept("MIRROR");
        }

        if (!bbqOk) {
            setSt(new SurfaceTexture(0));
            getSt().setDefaultBufferSize(width, height);
            setSurf(new Surface(getSt()));
        }

        if (getSurf() != null && Build.VERSION.SDK_INT >= 30) {
            try {
                getSurf().setFrameRate(fps, Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE);
            } catch (Throwable ignored) {}
        }
        return bbqOk;
    }

    public void createDesktopDisplay(DisplayManager dm,int width,int height,int dpi,float fps,int vdFlags) throws Exception {
        // Build VirtualDisplayConfig
        Class<?> vdcBCls = Class.forName("android.hardware.display.VirtualDisplayConfig$Builder");
        Object vdcB = vdcBCls.getConstructor(String.class, int.class, int.class, int.class)
                .newInstance("ExtBridgeSky0458-Desktop", width, height, dpi);
        vdcBCls.getMethod("setFlags", int.class).invoke(vdcB, vdFlags);
        try { vdcBCls.getMethod("setHomeSupported", boolean.class).invoke(vdcB, false); } catch (Throwable ignored) {}
        try { vdcBCls.getMethod("setDisplayImePolicy", int.class).invoke(vdcB, 0); } catch (Throwable ignored) {}
        try { vdcBCls.getMethod("setRequestedRefreshRate", float.class).invoke(vdcB, fps); } catch (Throwable ignored) {}
        vdcBCls.getMethod("setSurface", Surface.class).invoke(vdcB, getSurf());
        Object vdc = vdcBCls.getMethod("build").invoke(vdcB);

        setVd(virtuals.create(()->(VirtualDisplay) DisplayManager.class
                .getMethod("createVirtualDisplay",Class.forName("android.hardware.display.VirtualDisplayConfig"))
                .invoke(dm,vdc)));
    }

    public void prepareMirrorLayers(Class<?> scCls,Class<?> bCls,Object mir0) throws Exception {
        Object bRoot = bCls.getConstructor().newInstance();
        bCls.getMethod("setName", String.class).invoke(bRoot, "ExtRoot");
        bCls.getMethod("setContainerLayer").invoke(bRoot);
        bCls.getMethod("setHidden", boolean.class).invoke(bRoot, false);
        setRootSc(bCls.getMethod("build").invoke(bRoot));

        Object bBg = bCls.getConstructor().newInstance();
        bCls.getMethod("setName", String.class).invoke(bBg, "ExtBg");
        bCls.getMethod("setColorLayer").invoke(bBg);
        bCls.getMethod("setParent", scCls).invoke(bBg, getRootSc());
        bCls.getMethod("setHidden", boolean.class).invoke(bBg, false);
        setBgSc(bCls.getMethod("build").invoke(bBg));

        Object bMirWrap = bCls.getConstructor().newInstance();
        bCls.getMethod("setName", String.class).invoke(bMirWrap, "ExtMir0Clip");
        bCls.getMethod("setContainerLayer").invoke(bMirWrap);
        bCls.getMethod("setParent", scCls).invoke(bMirWrap, getRootSc());
        bCls.getMethod("setHidden", boolean.class).invoke(bMirWrap, false);
        setMir0WrapSc(bCls.getMethod("build").invoke(bMirWrap));

        Object bMirBg = bCls.getConstructor().newInstance();
        bCls.getMethod("setName", String.class).invoke(bMirBg, "ExtMir0Bg");
        bCls.getMethod("setColorLayer").invoke(bMirBg);
        bCls.getMethod("setParent", scCls).invoke(bMirBg, getMir0WrapSc());
        bCls.getMethod("setHidden", boolean.class).invoke(bMirBg, false);
        setMir0BgSc(bCls.getMethod("build").invoke(bMirBg));

        setMir0Sc(mir0);
        Object txInit = AndroidSurfaceTransactions.newSurfaceTx();
        try {
            AndroidSurfaceTransactions.reparent(txInit, getMir0Sc(), getMir0WrapSc());
            AndroidSurfaceTransactions.apply(txInit);
        } finally {
            AndroidSurfaceTransactions.closeSurfaceTx(txInit);
        }
    }

    public void prepareSideSurface(Class<?> scCls,Class<?> bCls,int width,int height) throws Exception {
        Object bSide = bCls.getConstructor().newInstance();
        bCls.getMethod("setName", String.class).invoke(bSide, "ExtMirrorSide");
        bCls.getMethod("setBLASTLayer").invoke(bSide);
        bCls.getMethod("setParent", scCls).invoke(bSide, getRootSc());
        bCls.getMethod("setHidden", boolean.class).invoke(bSide, false);
        setSideMirSc(bCls.getMethod("build").invoke(bSide));

        Class<?> bbqCls = Class.forName("android.graphics.BLASTBufferQueue");
        setSideBbq(bbqCls.getConstructor(String.class, boolean.class).newInstance("ExtSideBBQ", true));
        bbqCls.getMethod("update", scCls, int.class, int.class, int.class)
                .invoke(getSideBbq(), getSideMirSc(), width, height, 1);
        setSideSurf((Surface) bbqCls.getMethod("createSurface").invoke(getSideBbq()));
    }

    public int createSideDisplay(DisplayManager dm,int width,int height,int dpi,float fps) throws Exception {
        Class<?> vdcBCls = Class.forName("android.hardware.display.VirtualDisplayConfig$Builder");
        Method createVdM = DisplayManager.class.getMethod(
                "createVirtualDisplay", Class.forName("android.hardware.display.VirtualDisplayConfig"));
        // Prefer 0x1040B (with STEAL_TOP_FOCUS_DISABLED) then 0x40B (PUBLIC | PRESENTATION | OWN_CONTENT_ONLY | TRUSTED):
        // TRUSTED (0x400) is required so AppWidget PendingIntents do not hit ATM SecurityException
        // and so NavAssistService attaches ExtMirrorUnified at TYPE_ACCESSIBILITY_OVERLAY (layer 311000).
        int[] candidateFlags = new int[]{0x1040B, 0x40B};
        int chosenFlags = 0;
        for (int vdFlags : candidateFlags) {
            try {
                Object vdcB = vdcBCls.getConstructor(String.class, int.class, int.class, int.class)
                        .newInstance("ExtBridgeSky0458-Side", width, height, dpi);
                vdcBCls.getMethod("setFlags", int.class).invoke(vdcB, vdFlags);
                try { vdcBCls.getMethod("setHomeSupported", boolean.class).invoke(vdcB, false); } catch (Throwable ignored) {}
                try { vdcBCls.getMethod("setRequestedRefreshRate", float.class).invoke(vdcB, fps); } catch (Throwable ignored) {}
                vdcBCls.getMethod("setSurface", Surface.class).invoke(vdcB, getSideSurf());
                Object vdc = vdcBCls.getMethod("build").invoke(vdcB);
                setSideVd(virtuals.create(()->(VirtualDisplay)createVdM.invoke(dm,vdc)));
                if (getSideVd() != null && getSideVd().getDisplay() != null) {
                    chosenFlags = vdFlags;
                    break;
                }
            } catch (Throwable ignored) {
                setSideVd(null);
            }
        }
        return chosenFlags;
    }

    public void releaseFailedSide(int id){
        try { if (getSideVd() != null) { virtuals.release(getSideVd(),id); setSideVd(null); } } catch (Throwable ignored) {}
        try { if (getSideBbq() != null) { getSideBbq().getClass().getMethod("destroy").invoke(getSideBbq()); setSideBbq(null); } } catch (Throwable ignored) {}
        try { if (getSideSurf() != null) { getSideSurf().release(); setSideSurf(null); } } catch (Throwable ignored) {}
        if (getSideMirSc() != null) {
            try {
                Object txC = AndroidSurfaceTransactions.newSurfaceTx();
                try {
                    AndroidSurfaceTransactions.remove(txC, getSideMirSc());
                    AndroidSurfaceTransactions.apply(txC);
                } finally {
                    AndroidSurfaceTransactions.closeSurfaceTx(txC);
                }
                AndroidSurfaceTransactions.release(getSideMirSc());
            } catch (Throwable ignored) {}
            setSideMirSc(null);
        }
    }

    public void prepareMirrorCursor(Class<?> scCls,Class<?> bCls) throws Exception {
        Object bWrap = bCls.getConstructor().newInstance();
        bCls.getMethod("setName", String.class).invoke(bWrap, "ExtMirCursorWrap");
        bCls.getMethod("setContainerLayer").invoke(bWrap);
        bCls.getMethod("setParent", scCls).invoke(bWrap, getRootSc());
        bCls.getMethod("setHidden", boolean.class).invoke(bWrap, true);
        setMirCursorWrapSc(bCls.getMethod("build").invoke(bWrap));

        Object bCur = bCls.getConstructor().newInstance();
        bCls.getMethod("setName", String.class).invoke(bCur, "ExtMirCursor");
        bCls.getMethod("setBLASTLayer").invoke(bCur);
        bCls.getMethod("setParent", scCls).invoke(bCur, getMirCursorWrapSc());
        bCls.getMethod("setHidden", boolean.class).invoke(bCur, false);
        setMirCursorSc(bCls.getMethod("build").invoke(bCur));

        Class<?> bbqCls = Class.forName("android.graphics.BLASTBufferQueue");
        setMirCursorBbq(bbqCls.getConstructor(String.class, boolean.class).newInstance("ExtMirCursorBBQ", true));
        bbqCls.getMethod("update", scCls, int.class, int.class, int.class)
                .invoke(getMirCursorBbq(), getMirCursorSc(), 48, 48, 1);
        setMirCursorSurf((Surface) bbqCls.getMethod("createSurface").invoke(getMirCursorBbq()));
    }


    public void applyMirrorLayout(int physW,int physH,int curD0W,int curD0H,int mirX,int mirY,int mirW,int mirH,float fit,
                                  int sideMode,int edgeMarginPx,int leftW,int topH,boolean hasHoriz,boolean hasVert,boolean singleWing) throws Exception {
        Object tx = AndroidSurfaceTransactions.newSurfaceTx();
        try {
            AndroidSurfaceTransactions.setLayer(tx, getBgSc(), -1);
            float[] bgRgb = (sideMode > 0) ? new float[]{0.025f, 0.035f, 0.065f} : new float[]{0f, 0f, 0f};
            AndroidSurfaceTransactions.setColor(tx, getBgSc(), bgRgb);
            AndroidSurfaceTransactions.setAlpha(tx, getBgSc(), 1.0f);
            AndroidSurfaceTransactions.setWindowCrop(tx, getBgSc(), physW, physH);
            AndroidSurfaceTransactions.show(tx, getBgSc());

            // Hard physical-pixel clip container for Display 0 mirror so rotation/transition overflow can NEVER bleed into sidebars
            AndroidSurfaceTransactions.setLayer(tx, getMir0WrapSc(), 1);
            AndroidSurfaceTransactions.setAlpha(tx, getMir0WrapSc(), 1.0f);
            AndroidSurfaceTransactions.setPosition(tx, getMir0WrapSc(), (float) mirX, (float) mirY);
            AndroidSurfaceTransactions.setWindowCrop(tx, getMir0WrapSc(), mirW, mirH);
            AndroidSurfaceTransactions.show(tx, getMir0WrapSc());

            if (getMir0BgSc() != null) {
                AndroidSurfaceTransactions.setLayer(tx, getMir0BgSc(), -1);
                AndroidSurfaceTransactions.setColor(tx, getMir0BgSc(), new float[]{0f, 0f, 0f});
                AndroidSurfaceTransactions.setAlpha(tx, getMir0BgSc(), 1.0f);
                AndroidSurfaceTransactions.setWindowCrop(tx, getMir0BgSc(), mirW, mirH);
                AndroidSurfaceTransactions.show(tx, getMir0BgSc());
            }

            AndroidSurfaceTransactions.setLayer(tx, getMir0Sc(), 0);
            AndroidSurfaceTransactions.setAlpha(tx, getMir0Sc(), 1.0f);
            AndroidSurfaceTransactions.setScale(tx, getMir0Sc(), fit, fit);
            AndroidSurfaceTransactions.setWindowCrop(tx, getMir0Sc(), curD0W, curD0H);
            AndroidSurfaceTransactions.setPosition(tx, getMir0Sc(), 0f, 0f);
            AndroidSurfaceTransactions.show(tx, getMir0Sc());

            if (getSideMirSc() != null) {
                if (sideMode <= 0 || (!hasHoriz && !hasVert)) {
                    try { AndroidSurfaceTransactions.hide(tx, getSideMirSc()); } catch (Throwable ignored) {}
                } else {
                    AndroidSurfaceTransactions.setAlpha(tx, getSideMirSc(), 1.0f);
                    AndroidSurfaceTransactions.setPosition(tx, getSideMirSc(), 0f, 0f);
                    if (singleWing && AndroidSurfaceTransactions.hasCrop()) {
                        Rect wingCrop;
                        if (hasHoriz) {
                            wingCrop = (leftW < edgeMarginPx)
                                    ? new Rect(mirX + mirW, 0, physW, physH)
                                    : new Rect(0, 0, leftW, physH);
                        } else {
                            wingCrop = (topH < edgeMarginPx)
                                    ? new Rect(0, mirY + mirH, physW, physH)
                                    : new Rect(0, 0, physW, topH);
                        }
                        AndroidSurfaceTransactions.setLayer(tx, getSideMirSc(), 2);
                        AndroidSurfaceTransactions.setCrop(tx, getSideMirSc(), wingCrop);
                    } else {
                        AndroidSurfaceTransactions.setLayer(tx, getSideMirSc(), 0);
                        if (AndroidSurfaceTransactions.hasCrop()) {
                            AndroidSurfaceTransactions.setCrop(tx, getSideMirSc(), new Rect(0, 0, physW, physH));
                        } else {
                            AndroidSurfaceTransactions.setWindowCrop(tx, getSideMirSc(), physW, physH);
                        }
                    }
                    AndroidSurfaceTransactions.show(tx, getSideMirSc());
                }
            }

            AndroidSurfaceTransactions.setWindowCrop(tx, getRootSc(), physW, physH);
            AndroidSurfaceTransactions.apply(tx);
        } finally {
            AndroidSurfaceTransactions.closeSurfaceTx(tx);
        }
    }

    public boolean applyDesktopTransform(int physW,int physH,int virtW,int virtH,int rot) {
        Object tx = null;
        try {
            if (getMirrorSc() == null || getBgSc() == null || getRootSc() == null) return false;
            tx = AndroidSurfaceTransactions.newSurfaceTx();

            AndroidSurfaceTransactions.setLayer(tx, getBgSc(), 0);
            AndroidSurfaceTransactions.setColor(tx, getBgSc(), new float[]{0f, 0f, 0f});
            AndroidSurfaceTransactions.setAlpha(tx, getBgSc(), 1.0f);
            AndroidSurfaceTransactions.setWindowCrop(tx, getBgSc(), physW, physH);
            AndroidSurfaceTransactions.show(tx, getBgSc());

            int rotW = ((rot & 1) == 1) ? virtH : virtW;
            int rotH = ((rot & 1) == 1) ? virtW : virtH;
            float sx = physW / (float) Math.max(1, rotW);
            float sy = physH / (float) Math.max(1, rotH);
            float scale = Math.min(sx, sy);

            Matrix mat = new Matrix();
            mat.setRotate(rot * 90f);
            mat.postScale(scale, scale);
            RectF bounds = new RectF(0f, 0f, virtW, virtH);
            mat.mapRect(bounds);
            float posX = (physW - bounds.width()) * 0.5f - bounds.left;
            float posY = (physH - bounds.height()) * 0.5f - bounds.top;
            float[] mv = new float[9];
            mat.getValues(mv);

            AndroidSurfaceTransactions.setLayer(tx, getScaleSc(), 1);
            AndroidSurfaceTransactions.setMatrix(tx, getScaleSc(), mv[Matrix.MSCALE_X], mv[Matrix.MSKEW_Y], mv[Matrix.MSKEW_X], mv[Matrix.MSCALE_Y]);
            AndroidSurfaceTransactions.setPosition(tx, getScaleSc(), posX, posY);
            AndroidSurfaceTransactions.show(tx, getScaleSc());

            AndroidSurfaceTransactions.setLayer(tx, getMirrorSc(), 0);
            AndroidSurfaceTransactions.setAlpha(tx, getMirrorSc(), 1.0f);
            AndroidSurfaceTransactions.setWindowCrop(tx, getMirrorSc(), virtW, virtH);
            AndroidSurfaceTransactions.setPosition(tx, getMirrorSc(), 0f, 0f);
            AndroidSurfaceTransactions.show(tx, getMirrorSc());

            AndroidSurfaceTransactions.setWindowCrop(tx, getRootSc(), physW, physH);
            AndroidSurfaceTransactions.apply(tx);
            System.out.println("EXTBRIDGE_TRANSFORM virt=" + virtW + "x" + virtH + " rot=" + (rot * 90) + " phys=" + physW + "x" + physH + " scale=" + scale + " pos=" + posX + "," + posY);
            return true;
        } catch (Throwable t) {
            t.printStackTrace();
            return false;
        } finally {
            AndroidSurfaceTransactions.closeSurfaceTx(tx);
        }
    }

    public boolean reassert(Object wm,Method replaceContent,int extId) {
        Object tx = null;
        try {
            Object result=replaceContent.invoke(wm,extId,getRootSc());
            if(result instanceof Boolean && !((Boolean)result)) return false;
            tx = AndroidSurfaceTransactions.newSurfaceTx();
            AndroidSurfaceTransactions.setLayer(tx, getRootSc(), Integer.MAX_VALUE);
            AndroidSurfaceTransactions.setPosition(tx, getRootSc(), 0f, 0f);
            AndroidSurfaceTransactions.show(tx, getRootSc());
            AndroidSurfaceTransactions.apply(tx);
            return true;
        } catch (Throwable failure) {
            return false;
        } finally {
            AndroidSurfaceTransactions.closeSurfaceTx(tx);
        }
    }
}
