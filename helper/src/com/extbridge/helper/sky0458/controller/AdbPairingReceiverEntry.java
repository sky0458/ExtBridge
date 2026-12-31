package com.extbridge.helper.sky0458.controller;

import com.extbridge.helper.sky0458.protocol.ManifestComponents;
import com.extbridge.helper.sky0458.service.PairNotificationService;
import com.extbridge.helper.sky0458.service.ActivationFacadeService;
import com.extbridge.helper.sky0458.protocol.ActivationNotificationProtocol;

import android.app.ActivityOptions;
import android.app.RemoteInput;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.widget.Toast;

/**
 * Handles inline 6-digit Wireless Debugging pairing code input from the notification shade,
 * allowing users to pair without dismissing Android's pairing code popup.
 */
public class AdbPairingReceiverEntry extends BroadcastReceiver {
    private static PairNotificationService<Context> service;
    private static ActivationFacadeService<Context> activation;
    public static void install(PairNotificationService<Context> value,ActivationFacadeService<Context> facade){service=java.util.Objects.requireNonNull(value);activation=java.util.Objects.requireNonNull(facade);}

    @Override
    public void onReceive(final Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (ActivationNotificationProtocol.ACTION_STOP_PAIR_NOTIF.equals(action)) {
            activation.cancelPairingNotification(context);
            return;
        }
        if (!ActivationNotificationProtocol.ACTION_PAIR_REPLY.equals(action)) return;

        Bundle input = RemoteInput.getResultsFromIntent(intent);
        if (input == null) return;
        CharSequence raw = input.getCharSequence(ActivationNotificationProtocol.KEY_PAIR_INPUT);
        String text = service.text(raw);
        if (text.isEmpty()) {
            activation.showPairingNotification(context, "未输入配对码，请重新输入 6 位数字");
            return;
        }

        final Context appCtx = context.getApplicationContext();
        // Keep app process alive via ForegroundService instead of holding PendingResult >10s (ANR)
        service.keepProcessAlive(appCtx);
        activation.showPairingNotification(appCtx, "正在验证配对码并启动 ExtBridge...");
        activation.pairFromNotificationAsync(appCtx, text, new ActivationFacadeService.ProgressListener() {
            @Override
            public void onStep(String message) {
                activation.showPairingNotification(appCtx, message);
            }

            @Override
            public void onResult(boolean success, String message) {
                Toast.makeText(appCtx, message, Toast.LENGTH_LONG).show();
                if (!success) {
                    activation.showPairingNotification(appCtx, message);
                    return;
                }
                new Thread(() -> {
                    boolean connected = service.connected();
                    new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                        if (connected) {
                            activation.cancelPairingNotification(appCtx);
                            try {
                                Intent launch = new Intent().setClassName(appCtx,ManifestComponents.MAIN_ACTIVITY);
                                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                                if (Build.VERSION.SDK_INT >= 26) {
                                    ActivityOptions ao = ActivityOptions.makeBasic();
                                    ao.setLaunchDisplayId(0);
                                    appCtx.startActivity(launch, ao.toBundle());
                                } else {
                                    appCtx.startActivity(launch);
                                }
                            } catch (Throwable ignored) {}
                        } else {
                            activation.showPairingNotification(appCtx, message);
                        }
                    });
                }, "ExtPairCheck").start();
            }
        });
    }
}
