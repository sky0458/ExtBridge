package com.extbridge.daemon.repo.manager;
import android.content.*;
import android.os.*;
import java.util.concurrent.Executor;
import java.util.function.*;
/** Owns current Helper process Binder/death link, notification receiver and actual delivery lanes. */
public final class AndroidDaemonPeerChannel {
    private final AndroidHelperTransport transport;
    private final Supplier<Context> context;
    private final Supplier<IBinder> callback;
    private final BooleanSupplier shuttingDown;
    private final IntSupplier verifiedUid;
    private final IntPredicate trustedCaller;
    private final Runnable onDeath;
    private final Executor pushExecutor,ioExecutor;
    private final BiPredicate<Long,Boolean> pushAllowed;
    private final LongPredicate needAllowed;
    private final LongSupplier lastAttempt;
    private volatile IBinder token;
    public AndroidDaemonPeerChannel(AndroidHelperTransport transport,Supplier<Context> context,Supplier<IBinder> callback,BooleanSupplier shutdown,IntSupplier verifiedUid,
            IntPredicate trustedCaller,Runnable onDeath,Executor push,Executor io,BiPredicate<Long,Boolean> pushAllowed,LongPredicate needAllowed,LongSupplier lastAttempt){
        this.transport=transport;this.context=context;this.callback=callback;this.shuttingDown=shutdown;this.verifiedUid=verifiedUid;this.trustedCaller=trustedCaller;
        this.onDeath=onDeath;this.pushExecutor=push;this.ioExecutor=io;this.pushAllowed=pushAllowed;this.needAllowed=needAllowed;this.lastAttempt=lastAttempt;
    }
    public boolean alive(){IBinder t=token;return t!=null&&t.pingBinder();}
    public long lastAttempt(){return lastAttempt.getAsLong();}
    public void enqueue(boolean force){if(pushAllowed.test(SystemClock.uptimeMillis(),force))pushExecutor.execute(this::push);}
    public void notifySync(){
        try{
            if(shuttingDown.getAsBoolean()||!alive())return;
            ioExecutor.execute(()->{if(!shuttingDown.getAsBoolean()&&alive())transport.callHelperProvider("syncState",null);});
        }catch(Throwable ignored){}
    }
    public void registerNeedBinder(Context systemContext){
            try {
                IntentFilter flt = new IntentFilter();
                flt.addAction("com.extbridge.daemon.sky0458.NEED_BINDER");
                BroadcastReceiver needBinderRx = new BroadcastReceiver() {
                    @Override
                    public void onReceive(Context c, Intent i) {
                        if (i == null || !"com.extbridge.daemon.sky0458.NEED_BINDER".equals(i.getAction())) return;
                        if (Build.VERSION.SDK_INT >= 34) {
                            int senderUid = getSentFromUid();
                            if (!trustedCaller.test(senderUid)) return;
                        }
                        long now = SystemClock.uptimeMillis();
                        if(!needAllowed.test(now))return;
                        enqueue(false);
                    }
                };
                if (Build.VERSION.SDK_INT >= 33) {
                    context.get().registerReceiver(needBinderRx, flt, Context.RECEIVER_EXPORTED);
                    if (systemContext != null && systemContext != context.get()) {
                        try { systemContext.registerReceiver(needBinderRx, flt, Context.RECEIVER_EXPORTED); } catch (Throwable ignored) {}
                    }
                } else {
                    context.get().registerReceiver(needBinderRx, flt);
                    if (systemContext != null && systemContext != context.get()) {
                        try { systemContext.registerReceiver(needBinderRx, flt); } catch (Throwable ignored) {}
                    }
                }
            } catch (Throwable ignored) {}


    }
    private void push() {
        if (context.get() == null || callback.get() == null || shuttingDown.getAsBoolean()) return;
        if (verifiedUid.getAsInt() <= 0) return;
        boolean providerDelivered = false;
        try {
            Bundle b = new Bundle();
            b.putBinder("cb", callback.get());
            Bundle res = transport.isVerifiedHelperProviderOwner() ? transport.callHelperProvider("setBinder", b) : null;
            if (res != null && res.getBoolean("ok", false)) {
                providerDelivered = true;
                final IBinder tok = res.getBinder("proc");
                if (tok != null && tok != token) {
                    token = tok;
                    try {
                        tok.linkToDeath(() -> {
                            if (token == tok) {
                                token = null;
                                onDeath.run();
                            }
                        }, 0);
                    } catch (Throwable ignored) {}
                }
            }
            if (!providerDelivered) {
                // Fallback channel when OEM ROM hooks block shell->app ContentProvider calls under Root/su
                transport.sendBinderFallbackBroadcast(b);
            }
        } catch (Throwable t) {
            System.err.println("pushBinderToHelper failed: " + t);
            t.printStackTrace();
        }
        transport.startHelperService();
    }
    public void notifyEdge(boolean enter, float cx, float cy) {
        try {
            if (context.get() == null || shuttingDown.getAsBoolean()) return;
            Bundle b = new Bundle();
            b.putBoolean("enter", enter);
            b.putFloat("cx", cx);
            b.putFloat("cy", cy);
            transport.callHelperProvider("mirEdgeCapture", b);
        } catch (Throwable ignored) {}
    }
}
