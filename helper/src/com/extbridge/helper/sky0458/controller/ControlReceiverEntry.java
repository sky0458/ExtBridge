package com.extbridge.helper.sky0458.controller;

import com.extbridge.helper.sky0458.protocol.ManifestComponents;
import com.extbridge.helper.sky0458.service.ControlCommandService;



import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ControlReceiverEntry extends BroadcastReceiver {
    private static ControlCommandService<android.os.IBinder,Context> service;
    private static java.util.function.IntFunction<String> sideLabel;
    public static void install(ControlCommandService<android.os.IBinder,Context> value,java.util.function.IntFunction<String> label){
        service=java.util.Objects.requireNonNull(value);sideLabel=java.util.Objects.requireNonNull(label);
    }

    private static final ExecutorService sExec = Executors.newSingleThreadExecutor();
    private static final Handler sMain = new Handler(Looper.getMainLooper());

    private static void toastAsync(Context appCtx, String msg) {
        if (appCtx == null || msg == null) return;
        sMain.post(() -> Toast.makeText(appCtx, msg, Toast.LENGTH_SHORT).show());
    }

    /**
     * Non-exported receiver used exclusively by in-app Notification PendingIntents so internal
     * actions never need exported broadcast permissions.
     */
    private boolean internal(){return ManifestComponents.CONTROL_INTERNAL.equals(getClass().getName());}

    private boolean isTrustedBroadcastSender(Context context) {
        if (internal()) {
            return true;
        }
        // Exported ControlReceiver is enforced by android:permission="android.permission.INJECT_EVENTS"
        // (pure signature permission held by com.android.shell, impossible to grant to 3rd-party apps).
        // On Android 14+, when sender identity is explicitly shared (uid != INVALID_UID), also
        // enforce the strict UID allowlist.
        if (android.os.Build.VERSION.SDK_INT >= 34) {
            int uid = getSentFromUid();
            if (uid != android.os.Process.INVALID_UID) {
                return com.extbridge.common.service.PeerTrustService.protectedBroadcast(false,true,uid,android.os.Process.INVALID_UID,android.os.Process.myUid());
            }
        }
        return true;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) return;
        final String act = intent.getAction();
        if (act == null) return;
        if (!isTrustedBroadcastSender(context)) {
            return;
        }

        if ("com.extbridge.helper.sky0458.BINDER_PUSH".equals(act)) {
            if (internal() || service.stopping()) return;
            if (android.os.Build.VERSION.SDK_INT >= 34) {
                int uid = getSentFromUid();
                if (!com.extbridge.common.service.PeerTrustService.daemonBinderPush(false,false,true,uid,android.os.Process.INVALID_UID)) return;
            }
            android.os.Bundle extras = intent.getExtras();
            android.os.IBinder cb = (extras != null) ? extras.getBinder("cb") : null;
            service.binderPush(context,cb);
            return;
        }

        if ("com.extbridge.helper.sky0458.STATE_SYNC".equals(act)) {
            service.refresh(context);
            return;
        }
        if ("com.extbridge.helper.sky0458.EXIT_ALL".equals(act)) {
            Toast.makeText(context, "正在停止 ExtBridge 后台服务并退出…", Toast.LENGTH_SHORT).show();
            service.exit(context);
            return;
        }
        if ("com.extbridge.helper.sky0458.SET_DOCK_AUTO_HIDE".equals(act)) {
            boolean defVal = !service.dockEnabled(context);
            boolean en = intent.hasExtra("auto_hide")
                    ? intent.getBooleanExtra("auto_hide", defVal)
                    : intent.getBooleanExtra("enable", defVal);
            service.dock(context,en);
            return;
        }

        final Context appCtx = context.getApplicationContext();
        final Intent copy = new Intent(intent);
        final PendingResult pr = goAsync();
        sExec.execute(() -> {
            try {
                if ("com.extbridge.helper.sky0458.TOGGLE_INPUT".equals(act)) {
                    service.toggleInput(appCtx,mode->toastAsync(appCtx,mode==1?"键鼠已切换至：扩展屏":"键鼠已切换至：平板内屏"));
                } else if ("com.extbridge.helper.sky0458.REBUILD".equals(act)) {
                    service.rebuild();
                    toastAsync(appCtx, "正在刷新扩展屏输出...");
                } else if ("com.extbridge.helper.sky0458.LAUNCH_EXT_HOME".equals(act)) {
                    service.home();
                    toastAsync(appCtx, "已返回扩展屏桌面");
                } else if ("com.extbridge.helper.sky0458.TOGGLE_MIRROR".equals(act)) {
                    int sideMode = copy.getIntExtra("side_mode", -1);
                    int next = service.mirror(appCtx,sideMode,()->copy.getIntExtra("mode", -1));
                    toastAsync(appCtx, next == 1 ? "已切换为【原生镜像模式】" : "已切换为【ExtBridge DeX 扩展模式】");
                } else if ("com.extbridge.helper.sky0458.SET_MIRROR_SIDE_MODE".equals(act)) {
                    int sideMode = copy.hasExtra("side_mode")
                            ? copy.getIntExtra("side_mode", -1)
                            : copy.getIntExtra("mode", -1);
                    int next = service.mirrorSide(appCtx,sideMode);
                    toastAsync(appCtx, "镜像边栏：" + sideLabel.apply(next));
                } else if ("com.extbridge.helper.sky0458.SPLIT_ACTION".equals(act)) {
                    int splitAct = copy.getIntExtra("action", 3);
                    int arg = copy.getIntExtra("arg", 0);
                    String pkg = copy.getStringExtra("pkg");
                    String cls = copy.getStringExtra("cls");
                    service.split(appCtx,splitAct,arg,pkg,cls);
                } else if ("com.extbridge.helper.sky0458.SET_ROTATION".equals(act)) {
                    int rot = copy.hasExtra("rot")
                            ? copy.getIntExtra("rot", -1)
                            : copy.getIntExtra("rotation", -1);
                    service.rotation(appCtx,rot);
                }
            } catch (Throwable ignored) {
            } finally {
                pr.finish();
            }
        });
    }
}
