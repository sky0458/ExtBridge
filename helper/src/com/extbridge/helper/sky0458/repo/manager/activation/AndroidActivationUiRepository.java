package com.extbridge.helper.sky0458.repo.manager.activation;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.NotificationChannel;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import com.extbridge.helper.sky0458.model.DiscoveryEndpoints;
import com.extbridge.helper.sky0458.protocol.ManifestComponents;
import com.extbridge.helper.sky0458.protocol.ActivationNotificationProtocol;
import com.extbridge.helper.sky0458.repo.ActivationUiRepository;
public final class AndroidActivationUiRepository implements ActivationUiRepository<Context>{
    private static final String PAIR_CHANNEL_ID="extbridge_adb_pair";
    private static final int PAIR_NOTIF_ID=3901;
    private final Handler main=new Handler(Looper.getMainLooper());
    public Context applicationContext(Context ctx){return ctx.getApplicationContext();}
    public void post(Runnable r){main.post(r);}
    public void logFailure(String tag,String message){Log.e(tag,message);}
    public int userId(){return Math.max(0,android.os.Process.myUid()/100000);}
    public void show(Context ctx,String statusText,DiscoveryEndpoints ds){
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(
                    PAIR_CHANNEL_ID, "无线调试快速配对", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("在系统配对码弹窗上方直接输入6位配对码完成激活");
            nm.createNotificationChannel(ch);
        }

        RemoteInput remoteInput = new RemoteInput.Builder(ActivationNotificationProtocol.KEY_PAIR_INPUT)
                .setLabel("输入6位配对码（或 配对码:端口）")
                .build();
        Intent replyIntent = new Intent().setClassName(ctx,ManifestComponents.PAIR_RECEIVER);
        replyIntent.setAction(ActivationNotificationProtocol.ACTION_PAIR_REPLY);
        int mutFlag = Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0;
        PendingIntent replyPi = PendingIntent.getBroadcast(
                ctx, 2001, replyIntent, PendingIntent.FLAG_UPDATE_CURRENT | mutFlag);
        Notification.Action replyAction = new Notification.Action.Builder(
                android.R.drawable.ic_menu_send, "输入配对码", replyPi)
                .addRemoteInput(remoteInput)
                .build();

        Intent openIntent = new Intent().setClassName(ctx,ManifestComponents.MAIN_ACTIVITY);
        openIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent openPi = PendingIntent.getActivity(
                ctx, 2002, openIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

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
    public void cancel(Context ctx){
        NotificationManager nm=(NotificationManager)ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if(nm!=null)nm.cancel(PAIR_NOTIF_ID);
    }
}
