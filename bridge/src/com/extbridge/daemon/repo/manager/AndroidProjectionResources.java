package com.extbridge.daemon.repo.manager;
import android.graphics.SurfaceTexture;
import android.hardware.display.VirtualDisplay;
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
}
