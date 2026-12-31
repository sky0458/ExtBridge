package com.extbridge.daemon.repo.manager;
import android.graphics.Point;
import android.hardware.display.DisplayManager;
import android.view.Display;
import android.os.IBinder;
import java.lang.reflect.Method;
import java.util.*;
import java.util.function.*;
import com.extbridge.daemon.model.NativeModeFacts;
import com.extbridge.daemon.repo.ProjectionConfigRepository.ReportedMode;
/** Owns physical-mode API discovery, exact observed mode handle, and logical display-0 size observation. */
public final class AndroidDisplayModeControls {
    private final Supplier<DisplayManager> displayManager;
    private final Supplier<Display> selected;
    private final Function<String[],String> command;
    private final ToIntBiFunction<Object,String> readInt;
    private Method sMSetUserPreferredMode,sMGetDisplayInfo;
    private Object sSetUserPreferredTarget,sIDm;
    private int sSetUserPreferredArgCount;
    public AndroidDisplayModeControls(Supplier<DisplayManager> dm,Supplier<Display> selected,Function<String[],String> command,ToIntBiFunction<Object,String> readInt){
        this.displayManager=dm;this.selected=selected;this.command=command;this.readInt=readInt;
    }
    private String shell(String... args){return command.apply(args);}
    public void initialize(){
        try {
            Class<?> dmgCls = Class.forName("android.hardware.display.DisplayManagerGlobal");
            try { dmgCls.getMethod("disableLocalDisplayInfoCaches").invoke(null); } catch (Throwable ignored) {}
        } catch (Throwable ignored) {}
        try {
            Class<?> smCls = Class.forName("android.os.ServiceManager");
            IBinder dmB = (IBinder) smCls.getMethod("getService", String.class).invoke(null, "display");
            if (dmB != null) {
                sIDm = Class.forName("android.hardware.display.IDisplayManager$Stub")
                        .getMethod("asInterface", IBinder.class).invoke(null, dmB);
                if (sIDm != null) {
                    sMGetDisplayInfo = sIDm.getClass().getMethod("getDisplayInfo", int.class);
                }
            }
        } catch (Throwable ignored) {}

        initPreferred();
    }
    private void initPreferred() {
        // 1. DisplayManager (Android 17+ has 3-arg; some ROMs have 2-arg)
        try {
            sMSetUserPreferredMode = DisplayManager.class.getMethod("setUserPreferredDisplayMode", int.class, Display.Mode.class, boolean.class);
            sSetUserPreferredTarget = displayManager.get();
            sSetUserPreferredArgCount = 3;
            System.out.println("EXTBRIDGE_PHYS_API=DisplayManager(3)");
            return;
        } catch (Throwable ignored) {}
        try {
            sMSetUserPreferredMode = DisplayManager.class.getMethod("setUserPreferredDisplayMode", int.class, Display.Mode.class);
            sSetUserPreferredTarget = displayManager.get();
            sSetUserPreferredArgCount = 2;
            System.out.println("EXTBRIDGE_PHYS_API=DisplayManager(2)");
            return;
        } catch (Throwable ignored) {}

        // 2. DisplayManagerGlobal (Android 13-16 standard hidden API: 2-arg / 3-arg)
        try {
            Class<?> dmgCls = Class.forName("android.hardware.display.DisplayManagerGlobal");
            Object dmg = dmgCls.getMethod("getInstance").invoke(null);
            if (dmg != null) {
                try {
                    sMSetUserPreferredMode = dmgCls.getMethod("setUserPreferredDisplayMode", int.class, Display.Mode.class);
                    sSetUserPreferredTarget = dmg;
                    sSetUserPreferredArgCount = 2;
                    System.out.println("EXTBRIDGE_PHYS_API=DisplayManagerGlobal(2)");
                    return;
                } catch (Throwable ignored) {}
                try {
                    sMSetUserPreferredMode = dmgCls.getMethod("setUserPreferredDisplayMode", int.class, Display.Mode.class, boolean.class);
                    sSetUserPreferredTarget = dmg;
                    sSetUserPreferredArgCount = 3;
                    System.out.println("EXTBRIDGE_PHYS_API=DisplayManagerGlobal(3)");
                    return;
                } catch (Throwable ignored) {}
            }
        } catch (Throwable ignored) {}

        // 3. IDisplayManager Binder proxy directly (2-arg / 3-arg)
        try {
            Class<?> smCls = Class.forName("android.os.ServiceManager");
            IBinder dmB = (IBinder) smCls.getMethod("getService", String.class).invoke(null, "display");
            if (dmB != null) {
                Object idm = Class.forName("android.hardware.display.IDisplayManager$Stub")
                        .getMethod("asInterface", IBinder.class).invoke(null, dmB);
                if (idm != null) {
                    try {
                        sMSetUserPreferredMode = idm.getClass().getMethod("setUserPreferredDisplayMode", int.class, Display.Mode.class);
                        sSetUserPreferredTarget = idm;
                        sSetUserPreferredArgCount = 2;
                        System.out.println("EXTBRIDGE_PHYS_API=IDisplayManager(2)");
                        return;
                    } catch (Throwable ignored) {}
                    try {
                        sMSetUserPreferredMode = idm.getClass().getMethod("setUserPreferredDisplayMode", int.class, Display.Mode.class, boolean.class);
                        sSetUserPreferredTarget = idm;
                        sSetUserPreferredArgCount = 3;
                        System.out.println("EXTBRIDGE_PHYS_API=IDisplayManager(3)");
                        return;
                    } catch (Throwable ignored) {}
                }
            }
        } catch (Throwable ignored) {}
        System.err.println("EXTBRIDGE_PHYS_API=NONE (will fallback to cmd display)");
    }
    private boolean requestMode(int extDisplayId, Display.Mode chosenMode) {
        if (chosenMode == null) return false;
        if (sMSetUserPreferredMode != null && sSetUserPreferredTarget != null) {
            try {
                if (sSetUserPreferredArgCount == 3) {
                    sMSetUserPreferredMode.invoke(sSetUserPreferredTarget, extDisplayId, chosenMode, false);
                } else {
                    sMSetUserPreferredMode.invoke(sSetUserPreferredTarget, extDisplayId, chosenMode);
                }
                return true;
            } catch (Throwable t) {
                System.err.println("EXTBRIDGE_PHYS_INVOKE_FAILED: " + t);
                t.printStackTrace();
            }
        }
        try {
            String w = String.valueOf(chosenMode.getPhysicalWidth());
            String h = String.valueOf(chosenMode.getPhysicalHeight());
            String fps = String.format(java.util.Locale.US, "%.2f", chosenMode.getRefreshRate());
            String did = String.valueOf(extDisplayId);
            String out = shell("cmd", "display", "set-user-preferred-display-mode", w, h, fps, did, "false");
            if (out != null && out.toLowerCase().contains("error")) {
                out = shell("cmd", "display", "set-user-preferred-display-mode", w, h, fps, did);
            }
            System.out.println("EXTBRIDGE_PHYS_CMD_OUT=" + (out == null ? "" : out.trim()));
            return out == null || !out.toLowerCase().contains("error");
        } catch (Throwable t) {
            System.err.println("EXTBRIDGE_PHYS_CMD_FAILED: " + t);
        }
        return false;
    }
    public Point readDisplay0Size() {
        Point p = new Point(0, 0);
        try {
            if (sIDm != null && sMGetDisplayInfo != null) {
                Object di = sMGetDisplayInfo.invoke(sIDm, 0);
                if (di != null) {
                    int lw = readInt.applyAsInt(di,"logicalWidth");
                    int lh = readInt.applyAsInt(di,"logicalHeight");
                    if (lw > 0 && lh > 0) {
                        p.set(lw, lh);
                        return p;
                    }
                }
            }
        } catch (Throwable ignored) {}
        try {
            if (displayManager.get() != null) {
                Display d0 = displayManager.get().getDisplay(0);
                if (d0 != null) {
                    d0.getRealSize(p);
                }
            }
        } catch (Throwable ignored) {}
        return p;
    }
    public int selectedId(){Display d=selected.get();return d==null?-1:d.getDisplayId();}
    public NativeModeFacts currentMode(){Display d=selected.get();Display.Mode m=d==null?null:d.getMode();
        return m==null?null:new NativeModeFacts(m.getPhysicalWidth(),m.getPhysicalHeight(),m.getRefreshRate());}
    public List<ReportedMode> modes(){
        Display display=selected.get();if(display==null)return List.of();
        Display.Mode[] modes=display.getSupportedModes();if(modes==null)return List.of();
        int did=display.getDisplayId();List<ReportedMode> out=new ArrayList<>();
        for(Display.Mode m:modes){
            if(m==null){out.add(null);continue;}
            final Display.Mode observed=m;
            out.add(new ReportedMode(){
                public int id(){return observed.getModeId();}public int width(){return observed.getPhysicalWidth();}public int height(){return observed.getPhysicalHeight();}
                public float fps(){return observed.getRefreshRate();}
                public boolean request(){return requestMode(did,observed);}
            });
        }
        return out;
    }
}
