package com.extbridge.daemon.repo.manager;
import android.content.Context;
import android.os.IBinder;
import android.hardware.input.InputManager;
import android.view.InputEvent;
import java.lang.reflect.Method;
/** Owns actual Android service discovery and captured hidden Method capabilities. */
public final class AndroidDaemonServices{
    private Object sIIm,sWm,sAtm;
    private Method sMInjectInput,sMSetDisplayId,sMGetCursorPos,sMAddAssoc,sMRemAssoc,sMReplaceContent,sMMirrorDisplay,sMMoveDisplayToTop,sMStartActivity,sMFocusTopTask;
    public static Context systemContext()throws Exception{
        Class<?> atCls=Class.forName("android.app.ActivityThread");Object at=atCls.getMethod("systemMain").invoke(null);
        return (Context)atCls.getMethod("getSystemContext").invoke(at);
    }
    public void connect()throws Exception{
            Class<?> smCls = Class.forName("android.os.ServiceManager");
            Method getSvc = smCls.getMethod("getService", String.class);

            IBinder wmB = (IBinder) getSvc.invoke(null, "window");
            sWm = Class.forName("android.view.IWindowManager$Stub").getMethod("asInterface", IBinder.class).invoke(null, wmB);

            IBinder imB = (IBinder) getSvc.invoke(null, "input");
            sIIm = Class.forName("android.hardware.input.IInputManager$Stub").getMethod("asInterface", IBinder.class).invoke(null, imB);

            IBinder atmB = (IBinder) getSvc.invoke(null, "activity_task");
            sAtm = Class.forName("android.app.IActivityTaskManager$Stub").getMethod("asInterface", IBinder.class).invoke(null, atmB);


    }
    public void initializeReflection() {
        try {
            sMInjectInput = sIIm.getClass().getMethod("injectInputEvent", InputEvent.class, int.class);
        } catch (Throwable t) {
            for (Method m : sIIm.getClass().getMethods()) {
                if (m.getName().equals("injectInputEvent")) { sMInjectInput = m; break; }
            }
        }
        try {
            sMSetDisplayId = InputEvent.class.getMethod("setDisplayId", int.class);
        } catch (Throwable ignored) {}
        try {
            sMGetCursorPos = sIIm.getClass().getMethod("getCursorPositionInLogicalDisplay", int.class);
        } catch (Throwable ignored) {}
        try {
            sMAddAssoc = InputManager.class.getMethod("addUniqueIdAssociationByDescriptor", String.class, String.class);
            sMRemAssoc = InputManager.class.getMethod("removeUniqueIdAssociationByDescriptor", String.class);
        } catch (Throwable ignored) {}
        try {
            for (Method m : sWm.getClass().getMethods()) {
                if (m.getName().equals("replaceContentOnDisplay")) sMReplaceContent = m;
                else if (m.getName().equals("mirrorDisplay")) sMMirrorDisplay = m;
                else if (m.getName().equals("moveDisplayToTop") && m.getParameterCount() == 2) sMMoveDisplayToTop = m;
            }
        } catch (Throwable ignored) {}
        try {
            for (Method m : sAtm.getClass().getMethods()) {
                if (m.getName().equals("startActivity") && m.getParameterCount() == 11) {
                    sMStartActivity = m;
                } else if (m.getName().equals("focusTopTask") && m.getParameterCount() == 1) {
                    sMFocusTopTask = m;
                }
            }
        } catch (Throwable ignored) {}
    }
    public Object iIm(){return sIIm;}
    public Object wm(){return sWm;}
    public Object atm(){return sAtm;}
    public Method mInjectInput(){return sMInjectInput;}
    public Method mSetDisplayId(){return sMSetDisplayId;}
    public Method mGetCursorPos(){return sMGetCursorPos;}
    public Method mAddAssoc(){return sMAddAssoc;}
    public Method mRemAssoc(){return sMRemAssoc;}
    public Method mReplaceContent(){return sMReplaceContent;}
    public Method mMirrorDisplay(){return sMMirrorDisplay;}
    public Method mMoveDisplayToTop(){return sMMoveDisplayToTop;}
    public Method mStartActivity(){return sMStartActivity;}
    public Method mFocusTopTask(){return sMFocusTopTask;}
}
