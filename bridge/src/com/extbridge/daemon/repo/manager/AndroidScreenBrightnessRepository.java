package com.extbridge.daemon.repo.manager;
import android.content.Context;
import android.hardware.display.DisplayManager;
import android.provider.Settings;
import android.view.Display;
import java.util.function.*;
import com.extbridge.daemon.model.*;
import com.extbridge.daemon.repo.ScreenBrightnessRepository;
/** Actual original Settings/Display brightness calls; no journal or state ownership. */
public final class AndroidScreenBrightnessRepository implements ScreenBrightnessRepository {
    private final Supplier<Context> context;
    private final Supplier<DisplayManager> displayManager;
    private final BooleanSupplier selected;
    private final Runnable focus;
    private final Function<String[],String> shell;
    public AndroidScreenBrightnessRepository(Supplier<Context> context,Supplier<DisplayManager> displayManager,BooleanSupplier selected,Runnable focus,Function<String[],String> shell){
        this.context=context;this.displayManager=displayManager;this.selected=selected;this.focus=focus;this.shell=shell;
    }
    private String command(String... cmd){return shell.apply(cmd);}
    public boolean selectedExternalAccepted(){return selected.getAsBoolean();}
    public BrightnessMeasurement measurement(){
                    BrightnessMeasurement r=new BrightnessMeasurement();
                    try {
                        if (displayManager.get() != null) {
                            Display d0 = displayManager.get().getDisplay(0);
                            if (d0 != null) {
                                Object bi = Display.class.getMethod("getBrightnessInfo").invoke(d0);
                                if (bi != null) {
                                    float bm = bi.getClass().getField("brightnessMinimum").getFloat(bi);
                                    if (bm > 0f && bm <= 0.1f) r.minimum = bm;
                                    float cb = bi.getClass().getField("brightness").getFloat(bi);
                                    if (cb > 0f && cb <= 1f) r.current = cb;
                                }
                            }
                        }
                    } catch (Throwable ignored) {}


        return r;
    }
    public BrightnessRecord recordBeforeDim(float observedFraction){
                        int mode = 0;
                        int level = 1024;
                        try {
                            mode = Settings.System.getInt(context.get().getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, 0);
                            level = Settings.System.getInt(context.get().getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 1024);
                        } catch (Throwable ignored) {
                            String cur = command("sh", "-c",
                                    "printf '%s|%s' \"$(settings get system screen_brightness_mode)\" "
                                    + "\"$(settings get system screen_brightness)\"");
                            if (cur != null) {
                                String[] parts = cur.trim().split("\\|");
                                if (parts.length >= 1) {
                                    try { mode = Integer.parseInt(parts[0].trim()); } catch (Throwable ignored2) {}
                                }
                                if (parts.length >= 2) {
                                    try { level = Integer.parseInt(parts[1].trim()); } catch (Throwable ignored2) {}
                                }
                            }
                        }

        return new BrightnessRecord(mode,level,observedFraction);
    }
    public int readCurrentSetting() {
        int value=-1;
        try {
            if(context.get()!=null)value=Settings.System.getInt(context.get().getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,-1);
        } catch(Throwable ignored) {}
        if(value<=1) {
            String raw=command("settings","get","system","screen_brightness");
            try {if(raw!=null)value=Integer.parseInt(raw.trim());} catch(RuntimeException ignored){}
        }
        return value;
    }
    public void applyDim(float minimum){
                    command("sh", "-c",
                            "settings put system screen_brightness_mode 0; "
                            + "settings put system screen_brightness 1; "
                            + "cmd display set-brightness " + String.format(java.util.Locale.US, "%.6f", minimum) + " 2>/dev/null || true");

    }
    public void restore(int restoreInt,int restoreMode,float fraction){
                    try {
                        if (context.get() != null) {
                            Settings.System.putInt(context.get().getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, restoreInt);
                            Settings.System.putInt(context.get().getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, restoreMode);
                        }
                    } catch (Throwable ignored) {}
                    String floatCmd = (Float.isFinite(fraction) && fraction > 0.002f && fraction <= 1f)
                            ? ("cmd display set-brightness " + String.format(java.util.Locale.US, "%.6f", fraction) + " 2>/dev/null || true; ")
                            : "";
                    command("sh", "-c",
                            "settings put system screen_brightness " + restoreInt + "; "
                            + floatCmd
                            + "settings put system screen_brightness_mode " + restoreMode);

    }
    public void restoreFocusIfNeeded(){focus.run();}
}
