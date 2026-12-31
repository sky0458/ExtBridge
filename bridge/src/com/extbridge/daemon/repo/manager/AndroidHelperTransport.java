package com.extbridge.daemon.repo.manager;
import android.app.ActivityManager;
import android.content.*;
import android.content.pm.ProviderInfo;
import android.net.Uri;
import android.os.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.function.Supplier;
import java.util.function.IntSupplier;

/** Original verified-peer provider, fallback broadcast and Shell platform adapters. */
public final class AndroidHelperTransport {
    private final Supplier<Context> context;
    private final IntSupplier verifiedUid;
    public AndroidHelperTransport(Supplier<Context> context,IntSupplier verifiedUid){
        this.context=context;this.verifiedUid=verifiedUid;
    }
    public boolean isHelperProcessRunning() {
        int helperUid = verifiedUid.getAsInt();
        if (helperUid <= 0) return false;
        try {
            Class<?> smCls = Class.forName("android.os.ServiceManager");
            IBinder amB = (IBinder) smCls.getMethod("getService", String.class).invoke(null, "activity");
            if (amB == null) return false;
            Object am = Class.forName("android.app.IActivityManager$Stub").getMethod("asInterface", IBinder.class).invoke(null, amB);
            if (am == null) return false;
            @SuppressWarnings("unchecked")
            List<ActivityManager.RunningAppProcessInfo> procs =
                    (List<ActivityManager.RunningAppProcessInfo>) am.getClass().getMethod("getRunningAppProcesses").invoke(am);
            if (procs == null) return false;
            for (ActivityManager.RunningAppProcessInfo info : procs) {
                if (info != null && info.uid == helperUid && "com.extbridge.helper.sky0458".equals(info.processName)) {
                    return true;
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }

    public boolean isVerifiedHelperProviderOwner() {
        int helperUid = verifiedUid.getAsInt();
        if (helperUid <= 0 || context.get() == null) return false;
        try {
            ProviderInfo pi = context.get().getPackageManager().resolveContentProvider("com.extbridge.helper.sky0458.provider", 0);
            return pi != null && pi.applicationInfo != null
                    && pi.applicationInfo.uid == helperUid
                    && "com.extbridge.helper.sky0458".equals(pi.packageName);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public Bundle callHelperProvider(String method, Bundle extras) {
        if (context.get() == null || method == null || !isVerifiedHelperProviderOwner()) return null;
        Bundle res = null;
        try {
            ContentProviderClient cpc = context.get().getContentResolver()
                    .acquireUnstableContentProviderClient("com.extbridge.helper.sky0458.provider");
            if (cpc != null) {
                try {
                    res = cpc.call(method, null, extras);
                } finally {
                    try { cpc.close(); } catch (Throwable ignored) {}
                }
            }
            if (res == null) {
                res = context.get().getContentResolver().call(
                        Uri.parse("content://com.extbridge.helper.sky0458.provider"), method, null, extras);
            }
        } catch (Throwable ignored) {}
        if (res == null || !res.getBoolean("ok", false)) {
            if (isVerifiedHelperProviderOwner()) {
                res = callProviderViaAm("com.extbridge.helper.sky0458.provider", method, null, extras);
            }
        }
        return res;
    }

    public void sendBinderFallbackBroadcast(Bundle extras) {
        if (context.get() == null || extras == null || verifiedUid.getAsInt() <= 0) return;
        try {
            Intent bi = new Intent("com.extbridge.helper.sky0458.BINDER_PUSH");
            bi.setComponent(new ComponentName("com.extbridge.helper.sky0458", "com.extbridge.helper.sky0458.ControlReceiver"));
            bi.addFlags(Intent.FLAG_RECEIVER_FOREGROUND | Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
            bi.putExtras(extras);
            if (Build.VERSION.SDK_INT >= 34) {
                Bundle opts = android.app.BroadcastOptions.makeBasic()
                        .setShareIdentityEnabled(true)
                        .toBundle();
                context.get().sendBroadcast(bi, "android.permission.INJECT_EVENTS", opts);
            } else {
                context.get().sendBroadcast(bi, "android.permission.INJECT_EVENTS");
            }
        } catch (Throwable ignored) {}
    }

    private Bundle callProviderViaAm(String authority, String method, String arg, Bundle extras) {
        IBinder tok = new Binder();
        Object am = null;
        try {
            Class<?> smCls = Class.forName("android.os.ServiceManager");
            IBinder amB = (IBinder) smCls.getMethod("getService", String.class).invoke(null, "activity");
            am = Class.forName("android.app.IActivityManager$Stub").getMethod("asInterface", IBinder.class).invoke(null, amB);
            Object holder = am.getClass()
                    .getMethod("getContentProviderExternal", String.class, int.class, IBinder.class, String.class)
                    .invoke(am, authority, 0, tok, "*extbridge*");
            if (holder == null) return null;
            Object prov = holder.getClass().getField("provider").get(holder);
            if (prov == null) return null;
            Method callAttr5 = null;
            Method callStr5 = null;
            Method callStr6 = null;
            StringBuilder sigs = new StringBuilder();
            for (Method m : prov.getClass().getMethods()) {
                if (!m.getName().equals("call")) continue;
                Class<?>[] pts = m.getParameterTypes();
                sigs.append(Arrays.toString(pts)).append("; ");
                if (pts.length == 5 && pts[0].getName().equals("android.content.AttributionSource")) callAttr5 = m;
                else if (pts.length == 5 && pts[0] == String.class) callStr5 = m;
                else if (pts.length == 6 && pts[0] == String.class) callStr6 = m;
            }
            if (callAttr5 != null) {
                Class<?> asBuilderCls = Class.forName("android.content.AttributionSource$Builder");
                Object builder = asBuilderCls.getConstructor(int.class).newInstance(android.os.Process.myUid());
                asBuilderCls.getMethod("setPackageName", String.class).invoke(builder, "com.android.shell");
                Object attrSrc = asBuilderCls.getMethod("build").invoke(builder);
                return (Bundle) callAttr5.invoke(prov, attrSrc, authority, method, arg, extras);
            } else if (callStr5 != null) {
                return (Bundle) callStr5.invoke(prov, "com.android.shell", authority, method, arg, extras);
            } else if (callStr6 != null) {
                return (Bundle) callStr6.invoke(prov, "com.android.shell", null, authority, method, arg, extras);
            } else {
                System.err.println("callProviderViaAm no matching call overload: " + sigs);
            }
        } catch (Throwable t) {
            System.err.println("callProviderViaAm failed: " + t);
            t.printStackTrace();
        } finally {
            if (am != null) {
                try {
                    am.getClass().getMethod("removeContentProviderExternalAsUser", String.class, IBinder.class, int.class)
                            .invoke(am, authority, tok, 0);
                } catch (Throwable ignored) {
                    try {
                        am.getClass().getMethod("removeContentProviderExternal", String.class, IBinder.class)
                                .invoke(am, authority, tok);
                    } catch (Throwable ignored2) {}
                }
            }
        }
        return null;
    }

    public static Context fixShellContext(Context base) {
        try {
            Field fOp = base.getClass().getDeclaredField("mOpPackageName");
            fOp.setAccessible(true);
            fOp.set(base, "com.android.shell");
        } catch (Throwable ignored) {}
        try {
            Field fBase = base.getClass().getDeclaredField("mBasePackageName");
            fBase.setAccessible(true);
            fBase.set(base, "com.android.shell");
        } catch (Throwable ignored) {}
        try {
            Class<?> asBuilderCls = Class.forName("android.content.AttributionSource$Builder");
            Object builder = asBuilderCls.getConstructor(int.class).newInstance(android.os.Process.myUid());
            asBuilderCls.getMethod("setPackageName", String.class).invoke(builder, "com.android.shell");
            Object attrSrc = asBuilderCls.getMethod("build").invoke(builder);
            Field fAttr = base.getClass().getDeclaredField("mAttributionSource");
            fAttr.setAccessible(true);
            fAttr.set(base, attrSrc);
        } catch (Throwable ignored) {}
        return base;
    }

    public void startHelperService() {
        if (verifiedUid.getAsInt() <= 0) return;
        try {
            Intent svc = new Intent();
            svc.setComponent(new ComponentName("com.extbridge.helper.sky0458", "com.extbridge.helper.sky0458.BridgeService"));
            if (Build.VERSION.SDK_INT >= 26) {
                context.get().startForegroundService(svc);
            } else {
                context.get().startService(svc);
            }
        } catch (Throwable ignored) {}
    }
    public void configureVerifiedAppOps(java.util.function.Function<String[],String> shell){
        if(verifiedUid.getAsInt()<=0)return;
        try{shell.apply(new String[]{"appops","set","com.extbridge.helper.sky0458","10021","allow"});}catch(Throwable ignored){}
        try{shell.apply(new String[]{"appops","set","com.extbridge.helper.sky0458","ACCESS_RESTRICTED_SETTINGS","allow"});}catch(Throwable ignored){}
        try{shell.apply(new String[]{"appops","set","com.extbridge.helper.sky0458","SYSTEM_ALERT_WINDOW","allow"});}catch(Throwable ignored){}
    }
}
