package com.extbridge.helper.sky0458.repo.manager.activation;

import android.app.ActivityOptions;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;


import rikka.shizuku.Shizuku;

/**
 * Privileged shell bootstrap integration via Shizuku / Sui (dev.rikka.shizuku:api:13.1.5).
 * Coexists alongside built-in Wireless Debugging (libadb.so), Root (su), and PC ADB.
 */
public final class AndroidShizukuAccessRepository implements com.extbridge.helper.sky0458.repo.ShizukuAccessRepository<Context> {
    private static final String TAG = "ExtBridgeShizuku";
    public static final String SHIZUKU_PACKAGE = "moe.shizuku.privileged.api";
    public static final String SHIZUKU_WEBSITE = "https://shizuku.rikka.app/";
    public static final int REQUEST_CODE_PERMISSION = 3908;

    private final Handler sMain = new Handler(Looper.getMainLooper());
    private boolean sListenersAttached = false;
    private volatile Runnable sStateObserver;
    private volatile java.util.function.Consumer<Boolean> sPermCallback;
    private volatile long callbackEpoch;

    private final Shizuku.OnBinderReceivedListener sBinderReceivedListener = () -> {
        final Runnable obs = sStateObserver;
        long epoch=callbackEpoch;
        if(obs!=null)sMain.post(()->{if(epoch==callbackEpoch&&sStateObserver==obs)obs.run();});
    };

    private final Shizuku.OnBinderDeadListener sBinderDeadListener = () -> {
        final Runnable obs = sStateObserver;
        long epoch=callbackEpoch;
        if(obs!=null)sMain.post(()->{if(epoch==callbackEpoch&&sStateObserver==obs)obs.run();});
    };

    private final Shizuku.OnRequestPermissionResultListener sPermResultListener = (requestCode, grantResult) -> {
        if (requestCode != REQUEST_CODE_PERMISSION) return;
        final boolean granted = (grantResult == PackageManager.PERMISSION_GRANTED);
        long epoch=callbackEpoch;
        sMain.post(() -> {
            if(epoch!=callbackEpoch)return;
            final Runnable obs = sStateObserver;
            if (obs != null) obs.run();
            final java.util.function.Consumer<Boolean> cb = sPermCallback;
            if (cb != null) cb.accept(granted);
        });
    };

    public AndroidShizukuAccessRepository() {}

    public synchronized void bindUiCallbacks(Runnable stateObserver, java.util.function.Consumer<Boolean> permCallback) {
        callbackEpoch++;
        sStateObserver = stateObserver;
        sPermCallback = permCallback;
        if (!sListenersAttached) {
            try {
                Shizuku.addBinderReceivedListenerSticky(sBinderReceivedListener);
                Shizuku.addBinderDeadListener(sBinderDeadListener);
                Shizuku.addRequestPermissionResultListener(sPermResultListener);
                sListenersAttached = true;
            } catch (Throwable t) {
                Log.w(TAG, "Failed to attach Shizuku listeners", t);
            }
        } else if (stateObserver != null) {
            long epoch=callbackEpoch;
            sMain.post(()->{if(epoch==callbackEpoch&&sStateObserver==stateObserver)stateObserver.run();});
        }
    }

    public synchronized void unbindUiCallbacks() {
        callbackEpoch++;
        sStateObserver = null;
        sPermCallback = null;
    }

    public boolean installed(Context ctx) {
        if (ctx == null) return false;
        try {
            ctx.getPackageManager().getPackageInfo(SHIZUKU_PACKAGE, 0);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public boolean binderAlive() {
        try {
            return Shizuku.pingBinder();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public boolean preV11() {
        try {
            return Shizuku.pingBinder() && Shizuku.isPreV11();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public boolean permissionGranted() {
        try {
            if (!Shizuku.pingBinder() || Shizuku.isPreV11()) return false;
            return Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public boolean showRationale() {
        try {
            return Shizuku.pingBinder() && !Shizuku.isPreV11() && Shizuku.shouldShowRequestPermissionRationale();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public int remoteUid() {
        try {
            return Shizuku.pingBinder() ? Shizuku.getUid() : -1;
        } catch (Throwable ignored) {
            return -1;
        }
    }

    public boolean requestPermissionIfPossible() {
        try {
            if (!Shizuku.pingBinder() || Shizuku.isPreV11()) return false;
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) return true;
            if (Shizuku.shouldShowRequestPermissionRationale()) return false;
            Shizuku.requestPermission(REQUEST_CODE_PERMISSION);
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "requestPermission failed", t);
            return false;
        }
    }

    public boolean openAppOrWebsite(Context ctx) {
        if (ctx == null) return false;
        try {
            Intent launch = ctx.getPackageManager().getLaunchIntentForPackage(SHIZUKU_PACKAGE);
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                launchOnDisplay0(ctx, launch);
                return true;
            }
        } catch (Throwable ignored) {}
        try {
            Intent web = new Intent(Intent.ACTION_VIEW, Uri.parse(SHIZUKU_WEBSITE));
            web.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            launchOnDisplay0(ctx, web);
        } catch (Throwable ignored) {}
        return false;
    }

    private static void launchOnDisplay0(Context ctx, Intent intent) {
        try {
            ActivityOptions opts = ActivityOptions.makeBasic().setLaunchDisplayId(0);
            ctx.startActivity(intent, opts.toBundle());
        } catch (Throwable ignored) {
            ctx.startActivity(intent);
        }
    }

}
