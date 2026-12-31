package com.extbridge.daemon.repo.manager;
import android.app.ActivityOptions;
import android.graphics.Rect;
import android.os.Bundle;
import java.lang.reflect.Method;
import java.util.List;
import java.util.function.*;
import com.extbridge.daemon.model.TaskRect;
import com.extbridge.daemon.repo.TaskWindowRepository;
/** Android ATM/WCT reflection, task snapshot facts and original fallback commands. */
public final class AndroidTaskWindowRepository implements TaskWindowRepository{
    private final Supplier<Object> atm;private final IntSupplier displayId;private final Function<String[],String> command;
    public AndroidTaskWindowRepository(Supplier<Object> atm,IntSupplier displayId,Function<String[],String> command){this.atm=atm;this.displayId=displayId;this.command=command;}
    private String shell(String... args){return command.apply(args);}
    private static Rect rect(TaskRect r){return r==null?null:new Rect(r.left,r.top,r.right,r.bottom);}
    public boolean available(){return atm.get()!=null;}
    public TaskRect bounds(int tid){Rect r=boundsRaw(tid);return r==null?null:new TaskRect(r.left,r.top,r.right,r.bottom);}
    public boolean applyTransaction(int tid,Boolean top,int mode,TaskRect bounds){return applyRaw(tid,top,mode,rect(bounds));}
    public void resize(int tid,TaskRect bounds){resizeRaw(tid,rect(bounds));}
    public boolean bringSplitFront(int tid,TaskRect bounds){return bringFrontRaw(tid,rect(bounds));}
    public int windowingMode(int taskId) {
        if (taskId <= 0 || atm.get() == null) return 0;
        List<?> running = TaskReflection.invokeTaskQuery(atm.get(),"getTasks");
        if (running != null) {
            for (Object t : running) {
                if (t == null) continue;
                int tid = TaskReflection.readIntField(t, "taskId", TaskReflection.readIntField(t, "id", -1));
                if (tid == taskId) {
                    int wm = TaskReflection.readIntField(t, "windowingMode", 0);
                    if (wm != 0) return wm;
                    try {
                        Object cfg = t.getClass().getField("configuration").get(t);
                        if (cfg != null) {
                            Object wc = cfg.getClass().getField("windowConfiguration").get(cfg);
                            if (wc != null) {
                                return (Integer) wc.getClass().getMethod("getWindowingMode").invoke(wc);
                            }
                        }
                    } catch (Throwable ignored) {}
                    return wm;
                }
            }
        }
        return 0;
    }

    private Object findRootTaskInfo(int taskId) {
        if (taskId <= 0 || atm.get() == null) return null;
        try {
            if (displayId.getAsInt() > 0) {
                try {
                    List<?> infos = (List<?>) atm.get().getClass()
                            .getMethod("getAllRootTaskInfosOnDisplay", int.class)
                            .invoke(atm.get(), displayId.getAsInt());
                    if (infos != null) {
                        for (Object info : infos) {
                            if (info != null && info.getClass().getField("taskId").getInt(info) == taskId) {
                                return info;
                            }
                        }
                    }
                } catch (Throwable ignored) {}
            }
            List<?> all = (List<?>) atm.get().getClass().getMethod("getAllRootTaskInfos").invoke(atm.get());
            if (all != null) {
                for (Object info : all) {
                    if (info != null && info.getClass().getField("taskId").getInt(info) == taskId) {
                        return info;
                    }
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private Object findRootTaskToken(int taskId) {
        Object info = findRootTaskInfo(taskId);
        if (info == null) return null;
        try {
            return info.getClass().getField("token").get(info);
        } catch (Throwable ignored) {}
        return null;
    }

    private Rect boundsRaw(int taskId) {
        Object info = findRootTaskInfo(taskId);
        if (info == null) return null;
        try {
            Object cfg = info.getClass().getField("configuration").get(info);
            if (cfg != null) {
                Object wc = cfg.getClass().getField("windowConfiguration").get(cfg);
                if (wc != null) {
                    Object b = wc.getClass().getMethod("getBounds").invoke(wc);
                    if (b instanceof Rect) return new Rect((Rect) b);
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private boolean applyRaw(int taskId, Boolean alwaysOnTop, int windowingMode, Rect bounds) {
        if (taskId <= 0 || atm.get() == null) return false;
        try {
            Object tok = findRootTaskToken(taskId);
            if (tok == null) return false;
            Object wo = atm.get().getClass().getMethod("getWindowOrganizerController").invoke(atm.get());
            if (wo == null) return false;
            Class<?> wctCls = Class.forName("android.window.WindowContainerTransaction");
            Class<?> tokCls = Class.forName("android.window.WindowContainerToken");
            Object wct = wctCls.getConstructor().newInstance();
            if (alwaysOnTop != null) {
                wctCls.getMethod("setAlwaysOnTop", tokCls, boolean.class).invoke(wct, tok, alwaysOnTop);
            }
            if (windowingMode >= 0) {
                wctCls.getMethod("setWindowingMode", tokCls, int.class).invoke(wct, tok, windowingMode);
            }
            if (bounds != null) {
                wctCls.getMethod("setBounds", tokCls, Rect.class).invoke(wct, tok, bounds);
            }
            wo.getClass().getMethod("applyTransaction", wctCls).invoke(wo, wct);
            return true;
        } catch (Throwable ignored) {}
        return false;
    }

    public void setWindowingModeFallback(int taskId, int wmode) {
        if (taskId <= 0 || atm.get() == null) return;
        try {
            for (Method m : atm.get().getClass().getMethods()) {
                if (m.getName().equals("setTaskWindowingMode")) {
                    Class<?>[] pt = m.getParameterTypes();
                    if (pt.length == 2 && pt[0] == int.class && pt[1] == int.class) {
                        m.invoke(atm.get(), taskId, wmode);
                        return;
                    } else if (pt.length == 3 && pt[0] == int.class && pt[1] == int.class && pt[2] == boolean.class) {
                        m.invoke(atm.get(), taskId, wmode, false);
                        return;
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    public void clearAlwaysOnTopFallback(int taskId) {
        if (taskId <= 0 || atm.get() == null) return;
        try {
            for (Method m : atm.get().getClass().getMethods()) {
                if (m.getName().equals("setTaskAlwaysOnTop") && m.getParameterCount() == 2) {
                    m.invoke(atm.get(), taskId, false);
                    return;
                }
            }
        } catch (Throwable ignored) {}
    }

    private void resizeRaw(int taskId, Rect bounds) {
        if (taskId <= 0 || bounds == null || atm.get() == null) return;
        boolean resized = false;
        try {
            for (Method m : atm.get().getClass().getMethods()) {
                if (m.getName().equals("resizeTask")) {
                    Class<?>[] pt = m.getParameterTypes();
                    if (pt.length == 3 && pt[0] == int.class && pt[1] == Rect.class && pt[2] == int.class) {
                        m.invoke(atm.get(), taskId, bounds, 0);
                        resized = true;
                        break;
                    } else if (pt.length == 2 && pt[0] == int.class && pt[1] == Rect.class) {
                        m.invoke(atm.get(), taskId, bounds);
                        resized = true;
                        break;
                    }
                }
            }
        } catch (Throwable ignored) {}
        if (!resized) {
            shell("cmd", "activity", "task", "resize", String.valueOf(taskId),
                    String.valueOf(bounds.left), String.valueOf(bounds.top),
                    String.valueOf(bounds.right), String.valueOf(bounds.bottom));
        }
    }

    private boolean bringFrontRaw(int taskId, Rect bounds) {
        if (taskId <= 0 || atm.get() == null || displayId.getAsInt() <= 0) return false;
        try {
            ActivityOptions opts = ActivityOptions.makeBasic();
            opts.setLaunchDisplayId(displayId.getAsInt());
            opts.setLaunchBounds(bounds);
            try {
                ActivityOptions.class.getMethod("setLaunchWindowingMode", int.class).invoke(opts, 6);
            } catch (Throwable ignored) {}
            Bundle b = opts.toBundle();
            for (Method m : atm.get().getClass().getMethods()) {
                if (m.getName().equals("startActivityFromRecents") && m.getParameterCount() == 2) {
                    Object rc = m.invoke(atm.get(), taskId, b);
                    return !(rc instanceof Integer) || (Integer) rc >= 0;
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }

    public boolean remove(int taskId) {
        if (taskId <= 0 || atm.get() == null) return false;
        try {
            for (Method m : atm.get().getClass().getMethods()) {
                if (m.getName().equals("removeTask") && m.getParameterCount() == 1) {
                    Object r = m.invoke(atm.get(), taskId);
                    return !(r instanceof Boolean) || (Boolean) r;
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }
    public void moveToDisplay(int taskId){
        try {
            for (Method m : atm.get().getClass().getMethods()) {
                if (m.getName().equals("moveRootTaskToDisplay") && m.getParameterCount() == 2) {
                    m.invoke(atm.get(), taskId, displayId.getAsInt());
                    break;
                }
            }
        } catch (Throwable ignored) {}

    }
    public void enableResizeable(int taskId){
        boolean resModeOk = false;
        try {
            for (Method m : atm.get().getClass().getMethods()) {
                if (m.getName().equals("setTaskResizeable") && m.getParameterCount() == 2) {
                    m.invoke(atm.get(), taskId, 2);
                    resModeOk = true;
                    break;
                }
            }
        } catch (Throwable ignored) {}
        if (!resModeOk) {
            shell("cmd", "activity", "task", "resizeable", String.valueOf(taskId), "2");
        }

    }
}
