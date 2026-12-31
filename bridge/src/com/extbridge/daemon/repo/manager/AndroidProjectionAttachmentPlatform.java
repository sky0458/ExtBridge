package com.extbridge.daemon.repo.manager;
import android.hardware.display.DisplayManager;
import android.view.*;
import android.os.*;
import java.lang.reflect.Method;
import java.util.function.*;
import com.extbridge.daemon.model.*;
/** Actual creation, replacement, fallback and live resource swap; logical state is owned by runtime domain. */
public final class AndroidProjectionAttachmentPlatform{
    private final AndroidProjectionResources resources;
    private final Supplier<DisplayManager> dm;
    private final Supplier<Object> window;
    private final Supplier<Method> mirror,replace;
    private final IntConsumer ime;
    public AndroidProjectionAttachmentPlatform(AndroidProjectionResources resources,Supplier<DisplayManager> dm,Supplier<Object> wm,Supplier<Method> mirror,Supplier<Method> replace,IntConsumer ime){
        this.resources=resources;this.dm=dm;window=wm;this.mirror=mirror;this.replace=replace;this.ime=ime;
    }
    private static Class<?> sc()throws ClassNotFoundException{return Class.forName("android.view.SurfaceControl");}
    private static Class<?> builder()throws ClassNotFoundException{return Class.forName("android.view.SurfaceControl$Builder");}
    public boolean prepareDesktopSurface(int w,int h,float fps,Consumer<String> render)throws Exception{
        return resources.prepareDesktopSurface(sc(),builder(),w,h,fps,render);
    }
    public DesktopAttachment createDesktop(int w,int h,int dpi,float fps,int flags)throws Exception{
        resources.createDesktopDisplay(dm.get(),w,h,dpi,fps,flags);
        if(resources.getVd()==null||resources.getVd().getDisplay()==null)return null;
        Display vd=resources.getVd().getDisplay();String unique;
        try{unique=(String)Display.class.getMethod("getUniqueId").invoke(vd);}catch(Throwable t){unique=null;}
        return new DesktopAttachment(vd.getDisplayId(),unique);
    }
    private Object mirrorDisplaySafe(int displayId) {
        if (mirror.get() == null || window.get() == null) return null;
        try {
            Class<?> scCls = Class.forName("android.view.SurfaceControl");
            if (mirror.get().getParameterCount() == 2) {
                Object outSc = scCls.getConstructor().newInstance();
                Object ok = mirror.get().invoke(window.get(), displayId, outSc);
                return (ok instanceof Boolean && (Boolean) ok) ? outSc : null;
            }
            return mirror.get().invoke(window.get(), displayId);
        } catch (Throwable t) {
            t.printStackTrace();
            return null;
        }
    }
    public void desktopMirrorFallback(int id)throws Exception{
        if(mirror.get()!=null){
            resources.setMirrorSc(mirrorDisplaySafe(id));
            if(resources.getMirrorSc()!=null){
                Object tx0=AndroidSurfaceTransactions.newSurfaceTx();
                try{
                    AndroidSurfaceTransactions.reparent(tx0, resources.getMirrorSc(), resources.getScaleSc());
                    AndroidSurfaceTransactions.apply(tx0);
                }finally{AndroidSurfaceTransactions.closeSurfaceTx(tx0);}
            }
        }
    }
    public boolean prepareMirrorMain()throws Exception{
        Class<?> scCls=sc(),bCls=builder();Object mir0=mirrorDisplaySafe(0);
        if(mir0==null)return false;
        resources.prepareMirrorLayers(scCls,bCls,mir0);return true;
    }
    public void stockMirror(int extId){
        try{if(window.get()!=null&&replace.get()!=null)replace.get().invoke(window.get(),extId,null);}
        catch(Throwable t){System.err.println("EXTBRIDGE_REPLACE_CONTENT_NULL_ERR: "+t);}
    }
    public void prepareSideSurface(int w,int h)throws Exception{resources.prepareSideSurface(sc(),builder(),w,h);}
    public SideAttachment createSide(int w,int h,int dpi,float fps)throws Exception{
        int flags=resources.createSideDisplay(dm.get(),w,h,dpi,fps);
        if(resources.getSideVd()==null||resources.getSideVd().getDisplay()==null)return null;
        return new SideAttachment(resources.getSideVd().getDisplay().getDisplayId(),flags);
    }
    public void initializeCursor(AndroidMirrorCursorRenderer renderer,float x,float y)throws Exception{renderer.init(sc(),builder(),x,y);}
    public boolean canReplace(){return window.get()!=null&&replace.get()!=null;}
    public boolean reassert(int id){return resources.reassert(window.get(),replace.get(),id);}
    public void unbind(int id){
        try{if(window.get()!=null&&replace.get()!=null)replace.get().invoke(window.get(),id,null);}
        catch(Throwable t){System.err.println("EXTBRIDGE_UNBIND_WM_ERR extId="+id+": "+t);}
    }
    public boolean oldGestureValid(boolean mirrorMode,int drag){
        return mirrorMode?(drag==0||(resources.getSideVd()!=null&&resources.getSideVd().getDisplay()!=null&&resources.getSideVd().getDisplay().isValid()))
            :(resources.getVd()!=null&&resources.getVd().getDisplay()!=null&&resources.getVd().getDisplay().isValid());
    }
    public boolean resizeDesktop(int displayId,int w,int h,int dpi,float fps)throws Exception{
        Object newBbq=null;Surface newSurf=null;boolean swapped=false;
        try{
            Class<?> scCls=sc();Class<?> bbqCls=Class.forName("android.graphics.BLASTBufferQueue");
            Object oldBbq=resources.getBbq();Surface oldSurf=resources.getSurf();
            newBbq=bbqCls.getConstructor(String.class,boolean.class).newInstance("ExtBBQ",true);
            bbqCls.getMethod("update",scCls,int.class,int.class,int.class).invoke(newBbq,resources.getMirrorSc(),w,h,1);
            newSurf=(Surface)bbqCls.getMethod("createSurface").invoke(newBbq);
            if(newSurf!=null&&Build.VERSION.SDK_INT>=30)try{newSurf.setFrameRate(fps,Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE);}catch(Throwable ignored){}
            resources.getVd().resize(w,h,dpi);
            resources.getVd().setSurface(newSurf);
            ime.accept(displayId);
            resources.setBbq(newBbq);resources.setSurf(newSurf);swapped=true;
            if(oldSurf!=null)try{oldSurf.release();}catch(Throwable ignored){}
            if(oldBbq!=null)try{bbqCls.getMethod("destroy").invoke(oldBbq);}catch(Throwable ignored){}
            return true;
        }catch(Throwable t){
            t.printStackTrace();
            if(!swapped){
                if(newSurf!=null)try{newSurf.release();}catch(Throwable ignored){}
                if(newBbq!=null)try{newBbq.getClass().getMethod("destroy").invoke(newBbq);}catch(Throwable ignored){}
            }return false;
        }
    }
}
