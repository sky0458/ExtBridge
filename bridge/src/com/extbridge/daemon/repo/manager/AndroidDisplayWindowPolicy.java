package com.extbridge.daemon.repo.manager;
import android.content.Context;
import android.os.Build;
import android.provider.Settings;
import java.lang.reflect.*;
import java.util.function.*;
/** Actual per-display WM/IME policy, original platform fallback order; no global Settings writes on apply. */
public final class AndroidDisplayWindowPolicy{
    private final Supplier<Context> context;private final Supplier<Object> window;private final Function<String[],String> commands;
    private volatile boolean sSavedSysPrefs;private int sOrigForceResizable,sOrigNonResizableMw;
    public AndroidDisplayWindowPolicy(Supplier<Context> c,Supplier<Object> wm,Function<String[],String> commands){context=c;window=wm;this.commands=commands;}
    private String shell(String... args){return commands.apply(args);}
    private void setGlobalIntSafe(String key, int val) {
        try {
            if (context.get() != null && Settings.Global.putInt(context.get().getContentResolver(), key, val)) return;
        } catch (Throwable ignored) {}
        shell("settings", "put", "global", key, String.valueOf(val));
    }

    public void restoreGlobalFullscreenPrefs() {
        if (!sSavedSysPrefs) return;
        setGlobalIntSafe("force_resizable_activities", sOrigForceResizable);
        setGlobalIntSafe("enable_non_resizable_multi_window", sOrigNonResizableMw);
        sSavedSysPrefs = false;
    }

    public void applyDisplayFullscreenPolicy(int vdId, boolean enable) {
        // Never mutate global Settings.Global force_resizable_activities/enable_non_resizable_multi_window
        // as those globally affect tablet/phone Display 0 apps (WeChat, Quark, Pinduoduo, etc.).
        restoreGlobalFullscreenPrefs();

        if (vdId <= 0 || window.get() == null) return;
        // Keep system decors off on virtual display so Display 0 gesture navigation stays isolated,
        // while explicitly configuring DISPLAY_IME_POLICY_LOCAL (0) so physical-keyboard Chinese IME
        // candidate bars and soft keyboards mount on the external DeX VirtualDisplay instead of Display 0.
        try {
            window.get().getClass().getMethod("setShouldShowSystemDecors", int.class, boolean.class)
                    .invoke(window.get(), vdId, false);
        } catch (Throwable ignored) {}
        applyDisplayLocalImePolicy(vdId);
        boolean ignoredApplied = false;
        try {
            for (Method m : window.get().getClass().getMethods()) {
                if (m.getName().equals("setIgnoreOrientationRequest") && m.getParameterCount() == 2) {
                    m.invoke(window.get(), vdId, enable);
                    ignoredApplied = true;
                    break;
                }
            }
        } catch (Throwable ignored) {}
        if (!ignoredApplied) {
            shell("wm", "set-ignore-orientation-request", "-d", String.valueOf(vdId), enable ? "true" : "false");
        }

        boolean rotApplied = false;
        try {
            if (enable) {
                for (Method m : window.get().getClass().getMethods()) {
                    if (m.getName().equals("freezeDisplayRotation") && m.getParameterCount() == 3) {
                        m.invoke(window.get(), vdId, 0, "ExtBridge");
                        rotApplied = true;
                        break;
                    } else if (m.getName().equals("freezeDisplayRotation") && m.getParameterCount() == 2) {
                        m.invoke(window.get(), vdId, 0);
                        rotApplied = true;
                        break;
                    }
                }
            } else {
                for (Method m : window.get().getClass().getMethods()) {
                    if (m.getName().equals("thawDisplayRotation") && m.getParameterCount() == 2) {
                        m.invoke(window.get(), vdId, "ExtBridge");
                        rotApplied = true;
                        break;
                    } else if (m.getName().equals("thawDisplayRotation") && m.getParameterCount() == 1) {
                        m.invoke(window.get(), vdId);
                        rotApplied = true;
                        break;
                    }
                }
            }
        } catch (Throwable ignored) {}
        if (!rotApplied) {
            if (enable) {
                shell("wm", "user-rotation", "-d", String.valueOf(vdId), "lock", "0");
            } else {
                shell("wm", "user-rotation", "-d", String.valueOf(vdId), "free");
            }
        }

        try {
            for (Method m : window.get().getClass().getMethods()) {
                if (m.getName().equals("setDisplayWindowingMode") && m.getParameterCount() == 2) {
                    // Always keep VirtualDisplay default container mode as FULLSCREEN (1), never UNDEFINED (0),
                    // otherwise force_desktop_mode_on_external_displays=1 defaults the display to FREEFORM (5).
                    m.invoke(window.get(), vdId, 1);
                    break;
                }
            }
        } catch (Throwable ignored) {}
    }

    public void applyDisplayLocalImePolicy(int vdId) {
        if (vdId <= 0 || window.get() == null) return;
        boolean applied = false;
        try {
            Method setImeM = window.get().getClass().getMethod("setDisplayImePolicy", int.class, int.class);
            setImeM.invoke(window.get(), vdId, 0); // WindowManager.DISPLAY_IME_POLICY_LOCAL = 0
            applied = true;
            try {
                Method getImeM = window.get().getClass().getMethod("getDisplayImePolicy", int.class);
                Object cur = getImeM.invoke(window.get(), vdId);
                System.out.println("EXTBRIDGE_IME_POLICY vdId=" + vdId + " policy=" + cur);
            } catch (Throwable ignored) {
                System.out.println("EXTBRIDGE_IME_POLICY vdId=" + vdId + " set=LOCAL(0)");
            }
        } catch (NoSuchMethodException nsme) {
            // Android 11 (API 30) fallback prior to setDisplayImePolicy
            try {
                Method legacyM = window.get().getClass().getMethod("setShouldShowIme", int.class, boolean.class);
                legacyM.invoke(window.get(), vdId, true);
                applied = true;
                System.out.println("EXTBRIDGE_IME_POLICY vdId=" + vdId + " legacyShouldShowIme=true");
            } catch (Throwable t2) {
                System.err.println("EXTBRIDGE_IME_POLICY_LEGACY_ERR vdId=" + vdId + ": " + t2);
            }
        } catch (Throwable t) {
            Throwable root = (t instanceof InvocationTargetException && t.getCause() != null) ? t.getCause() : t;
            System.err.println("EXTBRIDGE_IME_POLICY_ERR vdId=" + vdId + ": " + root);
        }
        if (!applied && Build.VERSION.SDK_INT >= 31) {
            try {
                for (Method m : window.get().getClass().getMethods()) {
                    if ("setDisplayImePolicy".equals(m.getName()) && m.getParameterCount() == 2) {
                        m.invoke(window.get(), vdId, 0);
                        break;
                    }
                }
            } catch (Throwable ignored) {}
        }
    }
}
