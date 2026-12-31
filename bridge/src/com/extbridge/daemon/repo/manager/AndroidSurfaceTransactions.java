package com.extbridge.daemon.repo.manager;
import android.graphics.Rect;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/** Existing non-SDK reflection adapter. Method discovery or request acceptance
 * is not physical rendering support. Every invocation retains original exception semantics. */
public final class AndroidSurfaceTransactions {
    private AndroidSurfaceTransactions(){}
    private static Class<?> sScCls;
    private static Class<?> sScBuilderCls;
    private static Class<?> sTxCls;
    private static Constructor<?> sTxCtor;
    private static Method sTxSetLayer;
    private static Method sTxSetColor;
    private static Method sTxSetAlpha;
    private static Method sTxSetWindowCrop;
    private static Method sTxSetCrop;
    private static Method sTxSetPosition;
    private static Method sTxSetScale;
    private static Method sTxSetMatrix;
    private static Method sTxShow;
    private static Method sTxHide;
    private static Method sTxReparent;
    private static Method sTxRemove;
    private static Method sTxApply;
    private static Method sTxApplySync;
    private static Method sTxClose;
    private static Method sScRelease;

    public static void initSurfaceReflection() {
        try {
            sScCls = Class.forName("android.view.SurfaceControl");
            sScBuilderCls = Class.forName("android.view.SurfaceControl$Builder");
            sTxCls = Class.forName("android.view.SurfaceControl$Transaction");
            sTxCtor = sTxCls.getConstructor();
            sTxSetLayer = sTxCls.getMethod("setLayer", sScCls, int.class);
            sTxSetColor = sTxCls.getMethod("setColor", sScCls, float[].class);
            sTxSetAlpha = sTxCls.getMethod("setAlpha", sScCls, float.class);
            sTxSetWindowCrop = sTxCls.getMethod("setWindowCrop", sScCls, int.class, int.class);
            try { sTxSetCrop = sTxCls.getMethod("setCrop", sScCls, Rect.class); } catch (Throwable ignored) {}
            sTxSetPosition = sTxCls.getMethod("setPosition", sScCls, float.class, float.class);
            sTxSetScale = sTxCls.getMethod("setScale", sScCls, float.class, float.class);
            sTxSetMatrix = sTxCls.getMethod("setMatrix", sScCls, float.class, float.class, float.class, float.class);
            sTxShow = sTxCls.getMethod("show", sScCls);
            sTxHide = sTxCls.getMethod("hide", sScCls);
            sTxReparent = sTxCls.getMethod("reparent", sScCls, sScCls);
            sTxRemove = sTxCls.getMethod("remove", sScCls);
            sTxApply = sTxCls.getMethod("apply");
            try { sTxApplySync = sTxCls.getMethod("apply", boolean.class); } catch (Throwable ignored) {}
            try { sTxClose = sTxCls.getMethod("close"); } catch (Throwable ignored) {}
            sScRelease = sScCls.getMethod("release");
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    public static Object newSurfaceTx() throws Exception {
        if (sTxCtor == null) initSurfaceReflection();
        return sTxCtor.newInstance();
    }

    public static void closeSurfaceTx(Object tx) {
        if (tx == null) return;
        if (sTxClose != null) {
            try { sTxClose.invoke(tx); return; } catch (Throwable ignored) {}
        }
        if (tx instanceof AutoCloseable) {
            try { ((AutoCloseable) tx).close(); } catch (Throwable ignored) {}
        }
    }

    public static void setLayer(Object tx,Object surface,int layer) throws Exception {sTxSetLayer.invoke(tx,surface,layer);}
    public static void setColor(Object tx,Object surface,float[] color) throws Exception {sTxSetColor.invoke(tx,surface,color);}
    public static void setAlpha(Object tx,Object surface,float alpha) throws Exception {sTxSetAlpha.invoke(tx,surface,alpha);}
    public static void setWindowCrop(Object tx,Object surface,int width,int height) throws Exception {sTxSetWindowCrop.invoke(tx,surface,width,height);}
    public static void setCrop(Object tx,Object surface,Rect crop) throws Exception {sTxSetCrop.invoke(tx,surface,crop);}
    public static void setPosition(Object tx,Object surface,float x,float y) throws Exception {sTxSetPosition.invoke(tx,surface,x,y);}
    public static void setScale(Object tx,Object surface,float x,float y) throws Exception {sTxSetScale.invoke(tx,surface,x,y);}
    public static void setMatrix(Object tx,Object surface,float dsdx,float dtdx,float dsdy,float dtdy) throws Exception {sTxSetMatrix.invoke(tx,surface,dsdx,dtdx,dsdy,dtdy);}
    public static void show(Object tx,Object surface) throws Exception {sTxShow.invoke(tx,surface);}
    public static void hide(Object tx,Object surface) throws Exception {sTxHide.invoke(tx,surface);}
    public static void reparent(Object tx,Object surface,Object parent) throws Exception {sTxReparent.invoke(tx,surface,parent);}
    public static void remove(Object tx,Object surface) throws Exception {sTxRemove.invoke(tx,surface);}
    public static void apply(Object tx) throws Exception {sTxApply.invoke(tx);}
    public static void applySync(Object tx,boolean sync) throws Exception {sTxApplySync.invoke(tx,sync);}
    public static void release(Object surface) throws Exception {sScRelease.invoke(surface);}
    public static boolean hasCrop(){return sTxSetCrop!=null;}
    public static boolean hasApplySync(){return sTxApplySync!=null;}
    public static boolean hasRelease(){return sScRelease!=null;}
}
