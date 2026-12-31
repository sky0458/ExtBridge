package com.extbridge.daemon.repo.manager;
import android.os.SystemClock;
import com.extbridge.daemon.model.InjectionOutcome;
import android.view.InputDevice;
import android.view.InputEvent;
import android.view.MotionEvent;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.function.Supplier;
import java.util.function.BiPredicate;
import java.util.function.IntConsumer;

/** Existing event creation/recycling and reflection injection. Fail closed when
 * a non-default target cannot be explicitly stamped. No new input permission. */
public final class AndroidInputEventRepository {
    private final Supplier<Object> inputManager;
    private final Supplier<Method> injectMethod,displayIdMethod;
    private final BiPredicate<Integer,Boolean> targetAddressable;
    private final IntConsumer status;
    private volatile long sLastInjectDenyLogMs,lastMissingDisplayIdLogMs;
    public AndroidInputEventRepository(Supplier<Object> inputManager,Supplier<Method> injectMethod,Supplier<Method> displayIdMethod,
                                       BiPredicate<Integer,Boolean> targetAddressable,IntConsumer status){
        this.inputManager=inputManager;this.injectMethod=injectMethod;this.displayIdMethod=displayIdMethod;
        this.targetAddressable=targetAddressable;this.status=status;
    }

    public boolean invokeInjectInputMode(InputEvent ev,int targetDisplayId,int mode){
        return invokeDetailed(ev,targetDisplayId,mode).accepted;
    }

    public InjectionOutcome invokeDetailed(InputEvent ev,int targetDisplayId,int mode) {
        Object manager=inputManager.get();
        Method inject=injectMethod.get(),setter=displayIdMethod.get();
        if(ev==null||targetDisplayId<0||manager==null||inject==null)return new InjectionOutcome(false,targetDisplayId==0);
        if(!targetAddressable.test(targetDisplayId,setter!=null)){
            status.accept(-2);
            long now=SystemClock.uptimeMillis();
            if(now-lastMissingDisplayIdLogMs>5000L){
                lastMissingDisplayIdLogMs=now;
                System.err.println("EXTBRIDGE_INJECT_DISPLAY_ID_UNAVAILABLE");
            }
            return new InjectionOutcome(false,false);
        }
        boolean stamped=targetDisplayId==0;
        try {
            if(setter!=null){setter.invoke(ev,targetDisplayId);stamped=true;}
            Object res=inject.invoke(manager,ev,mode);
            boolean ok = !(res instanceof Boolean) || (Boolean) res;
            if (ok) status.accept(1);
            return new InjectionOutcome(ok,stamped);
        } catch (Throwable t) {
            if (mode != 0) {
                return invokeDetailed(ev,targetDisplayId,0);
            }
            Throwable root = (t instanceof InvocationTargetException && t.getCause() != null) ? t.getCause() : t;
            if (root instanceof SecurityException) {
                status.accept(-1);
                long now = SystemClock.uptimeMillis();
                if (now - sLastInjectDenyLogMs > 5000L) {
                    sLastInjectDenyLogMs = now;
                    System.err.println("EXTBRIDGE_INJECT_SECURITY_DENIED: " + root.getMessage());
                }
            } else {
                status.accept(-2);
                t.printStackTrace();
            }
            return new InjectionOutcome(false,stamped);
        }
    }

    public void dispatchTouchMotionWithDownTime(int action, long now, long downTime, float x, float y, int targetDisplayId) {
        MotionEvent.PointerProperties[] props = new MotionEvent.PointerProperties[1];
        props[0] = new MotionEvent.PointerProperties();
        props[0].id = 0;
        props[0].toolType = MotionEvent.TOOL_TYPE_FINGER;

        MotionEvent.PointerCoords[] coords = new MotionEvent.PointerCoords[1];
        coords[0] = new MotionEvent.PointerCoords();
        coords[0].x = x;
        coords[0].y = y;
        coords[0].pressure = (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) ? 0.0f : 1.0f;
        coords[0].size = 1.0f;

        MotionEvent ev = MotionEvent.obtain(downTime, now, action,
                1, props, coords, 0, 0, 1.0f, 1.0f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0);
        try {
            invokeInjectInputMode(ev,targetDisplayId,0);
        } finally {
            ev.recycle();
        }
    }

    public void dispatchMouseMotion(int action, long now, long mouseDownTime, float x, float y, int buttonState, int actionButton, float hscroll, float vscroll, int targetDisplayId) throws Exception {
        MotionEvent.PointerProperties[] props = new MotionEvent.PointerProperties[1];
        props[0] = new MotionEvent.PointerProperties();
        props[0].id = 0;
        props[0].toolType = MotionEvent.TOOL_TYPE_MOUSE;

        MotionEvent.PointerCoords[] coords = new MotionEvent.PointerCoords[1];
        coords[0] = new MotionEvent.PointerCoords();
        coords[0].x = x;
        coords[0].y = y;
        coords[0].pressure = (buttonState != 0) ? 1.0f : 0.0f;
        coords[0].size = 1.0f;
        if (action == MotionEvent.ACTION_SCROLL) {
            coords[0].setAxisValue(MotionEvent.AXIS_HSCROLL, hscroll);
            coords[0].setAxisValue(MotionEvent.AXIS_VSCROLL, vscroll);
        }

        long downTime = (action == MotionEvent.ACTION_HOVER_MOVE || action == MotionEvent.ACTION_SCROLL) ? now : mouseDownTime;
        MotionEvent ev = MotionEvent.obtain(downTime, now, action, 1, props, coords,
                0, buttonState, 1.0f, 1.0f, 0, 0, InputDevice.SOURCE_MOUSE, 0);
        if (actionButton != 0) {
            try { MotionEvent.class.getMethod("setActionButton", int.class).invoke(ev, actionButton); } catch (Throwable ignored) {}
        }
        try {
            invokeInjectInputMode(ev,targetDisplayId,0);
        } finally {
            ev.recycle();
        }
    }
}
