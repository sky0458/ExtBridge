package com.extbridge.helper.sky0458;

import com.extbridge.helper.sky0458.model.ActivationCommandResult;
import com.extbridge.helper.sky0458.model.ActivationState;
import com.extbridge.helper.sky0458.model.ActivationState.*;
import com.extbridge.helper.sky0458.service.ActivationRunService;
import com.extbridge.helper.sky0458.app.ActivationGraph;
import static com.extbridge.helper.sky0458.repo.manager.activation.BootstrapCommands.randomHex16;
import static com.extbridge.helper.sky0458.repo.manager.activation.BootstrapCommands.buildMultiApkUnzipFallback;
import static com.extbridge.helper.sky0458.repo.manager.activation.BootstrapCommands.buildShellSwapAndLaunchScript;
import static com.extbridge.helper.sky0458.repo.manager.activation.NativeAdbProcess.getPrivateAdbSocketFile;
import static com.extbridge.helper.sky0458.repo.manager.activation.NativeAdbProcess.getAdbFile;
import static com.extbridge.helper.sky0458.repo.manager.activation.DaemonArtifactRepository.computeAssetJarSha256;
import static com.extbridge.helper.sky0458.repo.manager.activation.DaemonArtifactRepository.stageBridgeJarWithSha256;
import com.extbridge.helper.sky0458.repo.manager.activation.NativeAdbProcess;
import com.extbridge.helper.sky0458.repo.manager.activation.BootstrapCommands;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayDeque;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Self-contained on-device ADB helper bundling native arm64-v8a adb (libadb.so),
 * NsdManager mDNS discovery for Wireless Debugging pairing/connect endpoints,
 * and RemoteInput notification support for typing the 6-digit pairing code
 * without dismissing Android's pairing popup.
 */
public final class AdbBootstrap {
    private static final String TAG = "ExtBridgeAdb";
    public static final String ACTION_PAIR_REPLY = "com.extbridge.helper.sky0458.ACTION_PAIR_REPLY";
    public static final String ACTION_STOP_PAIR_NOTIF = "com.extbridge.helper.sky0458.ACTION_STOP_PAIR_NOTIF";
    public static final String KEY_PAIR_INPUT = "pair_input";
    private static final String PAIR_CHANNEL_ID = "extbridge_adb_pair";
    private static final int PAIR_NOTIF_ID = 3901;
    private static final String SERVICE_PAIRING = "_adb-tls-pairing._tcp.";
    private static final String SERVICE_CONNECT = "_adb-tls-connect._tcp.";
    private static final String PREFS_NAME = "extbridge_prefs";
    private static final String KEY_AUTO_ROOT = "auto_root_enabled";
    private static final String KEY_AUTO_SHIZUKU = "auto_shizuku_enabled";
    private static final String KEY_AUTO_CLOSE_WIFI_ADB = "auto_close_wifi_adb";
    private static final ActivationRunService ACTIVATION=ActivationGraph.create();
    private static final com.extbridge.helper.sky0458.service.LocalActivationService LOCAL=ActivationGraph.localNetwork();
    private static final ThreadLocal<ActivationRunService.Attempt> ATTEMPT=new ThreadLocal<>();
    private static final Handler sMain = new Handler(Looper.getMainLooper());

    public static final class DiscoveryState {
        public String pairingHost = "";
        public int pairingPort = 0;
        public String connectHost = "";
        public int connectPort = 0;
    }

    public interface DiscoveryListener {
        void onDiscoveryUpdated(DiscoveryState state);
    }

    public interface ProgressListener {
        void onStep(String message);
        void onResult(boolean success, String message);
    }

    private static volatile com.extbridge.helper.sky0458.service.DiscoveryService DISCOVERY;
    private static volatile boolean sPairNotifShowing = false;

    private AdbBootstrap() {}

    public static ActivationState activationState(){return ACTIVATION.state();}
    public static String getLocalIpv4(){return LOCAL.localIpv4();}
    private static boolean isAllowedLocalHost(String host){return LOCAL.allowed(host);}
    public static String buildPcAdbCommand(){return BootstrapCommands.buildPcAdbCommand();}
    private interface Work {void run();}
    private static void submit(Route route,ProgressListener listener,Work action){
        boolean accepted=ACTIVATION.submit(route,attempt->{
            ATTEMPT.set(attempt);
            try{attempt.requireActive();action.run();}
            catch(java.util.concurrent.CancellationException cancelled){/* stale callbacks suppressed */}
            catch(Throwable failure){postResult(listener,false,"执行异常: "+failure.getClass().getSimpleName());}
            finally{ATTEMPT.remove();}
        });
        if(!accepted)postResult(listener,false,"已有激活流程进行中，请等待结束");
    }
    private static void phase(Phase phase){
        ActivationRunService.Attempt attempt=ATTEMPT.get();
        if(attempt!=null){attempt.requireActive();attempt.phase(phase);}
    }
    private static void requireActive(){
        ActivationRunService.Attempt attempt=ATTEMPT.get();
        if(attempt!=null)attempt.requireActive();
    }
    public static synchronized DiscoveryState getDiscoveryState(){
        DiscoveryState out=new DiscoveryState();
        if(DISCOVERY!=null){
            com.extbridge.helper.sky0458.model.DiscoveryEndpoints snapshot=DISCOVERY.snapshot();
            out.pairingHost=snapshot.pairingHost;out.pairingPort=snapshot.pairingPort;
            out.connectHost=snapshot.connectHost;out.connectPort=snapshot.connectPort;
        }
        return out;
    }
    public static synchronized void startDiscovery(Context ctx,DiscoveryListener listener){
        if(ctx==null)return;
        if(DISCOVERY==null)DISCOVERY=ActivationGraph.discovery(ctx);
        DISCOVERY.start(listener==null?null:snapshot->{
            DiscoveryState state=new DiscoveryState();
            state.pairingHost=snapshot.pairingHost;state.pairingPort=snapshot.pairingPort;
            state.connectHost=snapshot.connectHost;state.connectPort=snapshot.connectPort;
            listener.onDiscoveryUpdated(state);
        });
    }
    public static synchronized void stopDiscoveryIfIdle(){if(DISCOVERY!=null)DISCOVERY.stopIfIdle(sPairNotifShowing);}
    public static synchronized void stopDiscovery(){if(DISCOVERY!=null)DISCOVERY.stop();}

    private static void stopLocalAdbServerSync(Context appCtx) {
        if (appCtx == null) return;
        if (isNativeAdbAvailable(appCtx)) {
            try { NativeAdbProcess.runAdb(appCtx, 1500, "disconnect"); } catch (Throwable ignored) {}
            try { NativeAdbProcess.runAdb(appCtx, 2500, "kill-server"); } catch (Throwable ignored) {}
        }
        try {
            File sockFile = getPrivateAdbSocketFile(appCtx);
            if (sockFile.exists()) sockFile.delete();
        } catch (Throwable ignored) {}
    }

    public static void killLocalAdbServerAsync(final Context ctx) {
        if (ctx == null) return;
        final Context appCtx = ctx.getApplicationContext();
        ACTIVATION.cancelAndAfterIdle(() -> stopLocalAdbServerSync(appCtx));
    }

    public static boolean isNativeAdbAvailable(Context ctx) {
        File f = getAdbFile(ctx);
        return f.exists() && f.canExecute();
    }

    public static void pairAndBootstrapAsync(
            final Context ctx,
            final String pairHost,
            final int pairPort,
            final String pairCode,
            final String connectHost,
            final int connectPort,
            final ProgressListener listener) {
        final Context appCtx = ctx.getApplicationContext();
        submit(Route.WIRELESS_PAIR,listener,() -> {
            try {
                pairAndBootstrapSync(appCtx, pairHost, pairPort, pairCode, connectHost, connectPort, listener);
            } catch (Throwable t) {
                Log.e(TAG,"pairAndBootstrap failed: "+t.getClass().getSimpleName());
                postResult(listener,false,"执行异常: "+t.getClass().getSimpleName());
            }
        });
    }

    public static void connectAndBootstrapAsync(
            final Context ctx,
            final String connectHost,
            final int connectPort,
            final ProgressListener listener) {
        final Context appCtx = ctx.getApplicationContext();
        submit(Route.WIRELESS_CONNECT,listener,() -> {
            try {
                connectAndBootstrapSync(appCtx, connectHost, connectPort, listener);
            } catch (Throwable t) {
                Log.e(TAG,"connectAndBootstrap failed: "+t.getClass().getSimpleName());
                postResult(listener,false,"执行异常: "+t.getClass().getSimpleName());
            }
        });
    }

    public static void pairFromNotificationAsync(
            final Context ctx,
            final String rawInput,
            final ProgressListener listener) {
        final Context appCtx = ctx.getApplicationContext();
        submit(Route.NOTIFICATION_PAIR,listener,() -> {
            DiscoveryState ds = getDiscoveryState();
            com.extbridge.helper.sky0458.model.PairingInput parsed=com.extbridge.helper.sky0458.domain.PairingInputDomain.parse(rawInput,ds.pairingHost,ds.pairingPort,getLocalIpv4());
            String code=parsed.code,host=parsed.host;
            int pairPort=parsed.port;

            if (code.isEmpty()) {
                postResult(listener, false, "请输入 6 位配对码");
                return;
            }
            if (!isAllowedLocalHost(host)) {
                postResult(listener, false, "安全拦截：配对地址仅允许本机 IP（拒绝外部地址 " + host + "）");
                return;
            }
            if (pairPort <= 0 || pairPort > 65535) {
                postResult(listener, false, "未自动发现配对端口，请按「配对码:端口」输入（例如 551857:36565）");
                return;
            }
            pairAndBootstrapSync(appCtx, host, pairPort, code, ds.connectHost, ds.connectPort, listener);
        });
    }

    private static com.extbridge.helper.sky0458.service.ActivationFlowService activationFlow(Context ctx) {
        return com.extbridge.helper.sky0458.app.ActivationGraph.flow(ctx,()->{
            DiscoveryState ds=getDiscoveryState();
            return new com.extbridge.helper.sky0458.model.DiscoveryEndpoints(ds.pairingHost,ds.pairingPort,ds.connectHost,ds.connectPort);
        },()->cancelPairingNotification(ctx),AdbBootstrap::requireActive);
    }
    private static com.extbridge.helper.sky0458.model.ActivationProgress progress(ProgressListener listener){
        return new com.extbridge.helper.sky0458.model.ActivationProgress(){
            public void phase(Phase p){AdbBootstrap.phase(p);}
            public void step(String text){postStep(listener,text);}
            public void result(boolean ok,String text){postResult(listener,ok,text);}
            public void requireActive(){AdbBootstrap.requireActive();}
        };
    }
    private static void pairAndBootstrapSync(Context ctx,String host,int port,String code,String connect,int connectPort,ProgressListener listener){
        activationFlow(ctx).pair(host,port,code,connect,connectPort,progress(listener));
    }
    private static void connectAndBootstrapSync(Context ctx,String host,int port,ProgressListener listener){
        activationFlow(ctx).connect(host,port,progress(listener));
    }

    private static com.extbridge.helper.sky0458.service.ActivationPreferencesService activationPrefs(Context ctx){return ActivationGraph.preferences(ctx);}
    public static boolean isAutoCloseWifiAdbEnabled(Context ctx){return activationPrefs(ctx).enabled(com.extbridge.helper.sky0458.model.ActivationPreferenceFlag.AUTO_CLOSE_WIFI_ADB);}
    public static void setAutoCloseWifiAdbEnabled(Context ctx,boolean enabled){activationPrefs(ctx).set(com.extbridge.helper.sky0458.model.ActivationPreferenceFlag.AUTO_CLOSE_WIFI_ADB,enabled);}
    public static boolean isAutoRootEnabled(Context ctx){return activationPrefs(ctx).enabled(com.extbridge.helper.sky0458.model.ActivationPreferenceFlag.AUTO_ROOT);}
    public static void setAutoRootEnabled(Context ctx,boolean enabled){activationPrefs(ctx).set(com.extbridge.helper.sky0458.model.ActivationPreferenceFlag.AUTO_ROOT,enabled);}
    public static boolean isAutoShizukuEnabled(Context ctx){return activationPrefs(ctx).enabled(com.extbridge.helper.sky0458.model.ActivationPreferenceFlag.AUTO_SHIZUKU);}
    public static void setAutoShizukuEnabled(Context ctx,boolean enabled){activationPrefs(ctx).set(com.extbridge.helper.sky0458.model.ActivationPreferenceFlag.AUTO_SHIZUKU,enabled);}

    public static boolean hasSuBinaryHint(){return NativeAdbProcess.hasSuBinaryHint();}

    public static void rootBootstrapAsync(Context ctx,boolean markAutoRoot,ProgressListener listener) {
        Context app=ctx.getApplicationContext();
        submit(Route.ROOT,listener,()->activationFlow(app).root(markAutoRoot,progress(listener)));
    }

    public static void shizukuBootstrapAsync(Context ctx,boolean markAutoShizuku,ProgressListener listener) {
        Context app=ctx.getApplicationContext();
        submit(Route.SHIZUKU,listener,()->activationFlow(app).shizuku(markAutoShizuku,progress(listener)));
    }

    public static String buildDaemonBootstrapScript(String stagedJarPath) {
        return buildDaemonBootstrapScript(stagedJarPath, "");
    }

    public static String buildDaemonBootstrapScript(String stagedJarPath,String expectedSha256){
        return BootstrapCommands.buildDaemonBootstrapScript(stagedJarPath,expectedSha256,Math.max(0,android.os.Process.myUid()/100000));
    }

    public static void showPairingNotification(Context ctx, String statusText) {
        sPairNotifShowing = true;
        if ((DISCOVERY==null||!DISCOVERY.started()) && ctx!=null) {
            startDiscovery(ctx.getApplicationContext(), null);
        }
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(
                    PAIR_CHANNEL_ID, "无线调试快速配对", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("在系统配对码弹窗上方直接输入6位配对码完成激活");
            nm.createNotificationChannel(ch);
        }

        RemoteInput remoteInput = new RemoteInput.Builder(KEY_PAIR_INPUT)
                .setLabel("输入6位配对码（或 配对码:端口）")
                .build();
        Intent replyIntent = new Intent(ctx, AdbPairingReceiver.class);
        replyIntent.setAction(ACTION_PAIR_REPLY);
        int mutFlag = Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0;
        PendingIntent replyPi = PendingIntent.getBroadcast(
                ctx, 2001, replyIntent, PendingIntent.FLAG_UPDATE_CURRENT | mutFlag);
        Notification.Action replyAction = new Notification.Action.Builder(
                android.R.drawable.ic_menu_send, "输入配对码", replyPi)
                .addRemoteInput(remoteInput)
                .build();

        Intent openIntent = new Intent(ctx, MainActivity.class);
        openIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent openPi = PendingIntent.getActivity(
                ctx, 2002, openIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        DiscoveryState ds = getDiscoveryState();
        String body = statusText;
        if (body == null || body.isEmpty()) {
            body = ds.pairingPort > 0
                    ? ("已发现配对端口 " + ds.pairingPort + "，下拉后点「输入配对码」填6位数字即可")
                    : "打开系统「使用配对码配对设备」后，点下方「输入配对码」直接输入（格式: 配对码 或 配对码:端口）";
        }

        Notification.Builder nb = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(ctx, PAIR_CHANNEL_ID)
                : new Notification.Builder(ctx);
        nb.setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
                .setContentTitle("ExtBridge 无线调试配对助手")
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setContentIntent(openPi)
                .addAction(replyAction)
                .setOnlyAlertOnce(true)
                .setAutoCancel(false);

        nm.notify(PAIR_NOTIF_ID, nb.build());
    }

    public static void cancelPairingNotification(Context ctx) {
        sPairNotifShowing = false;
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(PAIR_NOTIF_ID);
    }

    private static void postStep(final ProgressListener l, final String msg) {
        ActivationRunService.Attempt attempt=ATTEMPT.get();
        if(l!=null)sMain.post(()->{if(attempt==null||attempt.canNotify())l.onStep(msg);});
    }

    private static void postResult(final ProgressListener l, final boolean ok, final String msg) {
        ActivationRunService.Attempt attempt=ATTEMPT.get();
        if(attempt!=null&&attempt.active())attempt.phase(ok?Phase.CONNECTED:Phase.FAILED);
        if(l!=null)sMain.post(()->{if(attempt==null||attempt.canNotify())l.onResult(ok,msg);});
    }

    private static int parseIntSafe(String s, int def) {
        try { return Integer.parseInt(s.trim()); } catch (Throwable t) { return def; }
    }
}
