package com.extbridge.helper.sky0458.repo.manager;
import android.os.IBinder;
import android.os.Parcel;
/** Existing trusted daemon binder, death linkage and control socket transport. */
public final class BinderConnectionRepository {
    private static final String BINDER_DESC="com.extbridge.daemon.IBridgeControl";
    private BinderConnectionRepository(){}
    private static final OwnedConnection<IBinder> CONNECTION=new OwnedConnection<>();
    private static volatile IBinder sLinkedBinder;
    private static final java.util.concurrent.CopyOnWriteArraySet<Runnable> sBinderListeners =
            new java.util.concurrent.CopyOnWriteArraySet<>();

    public static void setOnBinderReady(Runnable r) {
        if (r != null) sBinderListeners.add(r);
    }

    public static void removeOnBinderReady(Runnable r) {
        if (r != null) sBinderListeners.remove(r);
    }

    private static synchronized void linkBinderDeath(final IBinder b) {
        if (b == null || b == sLinkedBinder) return;
        sLinkedBinder = b;
        try {
            b.linkToDeath(() -> {
                CONNECTION.clear(b);
                synchronized(BinderConnectionRepository.class){if(sLinkedBinder==b)sLinkedBinder=null;}
            }, 0);
        } catch (Throwable ignored) {}
    }

    public static Parcel obtainInterfaceParcel() {
        Parcel p = Parcel.obtain();
        p.writeInterfaceToken(BINDER_DESC);
        return p;
    }

    public static void setBinder(IBinder b) {
        if (b != null && b.pingBinder()) {
            try {
                if (!BINDER_DESC.equals(b.getInterfaceDescriptor())) {
                    return;
                }
            } catch (Throwable t) {
                return;
            }
            CONNECTION.install(b);
            linkBinderDeath(b);
            for (Runnable r : sBinderListeners) {
                try { r.run(); } catch (Throwable ignored) {}
            }
        }
    }

    public static void sendCtlSocketCmdAsync(final String cmd) {
        new Thread(() -> {
            android.net.LocalSocket sock = null;
            try {
                sock = new android.net.LocalSocket();
                sock.connect(new android.net.LocalSocketAddress(
                        "com.extbridge.daemon.sky0458.ctl", android.net.LocalSocketAddress.Namespace.ABSTRACT));
                android.net.Credentials peer = sock.getPeerCredentials();
                if (peer == null || (peer.getUid() != 0 && peer.getUid() != 1000 && peer.getUid() != 2000)) {
                    return;
                }
                sock.setSoTimeout(2500);
                sock.getOutputStream().write((cmd + "\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
                sock.getOutputStream().flush();
                sock.getInputStream().read();
            } catch (Throwable ignored) {
            } finally {
                if (sock != null) {
                    try { sock.close(); } catch (Throwable ignored) {}
                }
            }
        }, "ExtCtlPing").start();
    }

    public static void requestBinder(android.content.Context ctx) {
        sendCtlSocketCmdAsync("NEED_BINDER");
        if (ctx == null) return;
        try {
            android.os.Bundle opts = null;
            if (android.os.Build.VERSION.SDK_INT >= 34) {
                opts = android.app.BroadcastOptions.makeBasic()
                        .setShareIdentityEnabled(true)
                        .toBundle();
            }
            android.content.Intent i1 = new android.content.Intent("com.extbridge.daemon.sky0458.NEED_BINDER");
            i1.setPackage("android");
            if (opts != null) ctx.sendBroadcast(i1, null, opts);
            else ctx.sendBroadcast(i1);

            android.content.Intent i2 = new android.content.Intent("com.extbridge.daemon.sky0458.NEED_BINDER");
            i2.setPackage("com.android.shell");
            if (opts != null) ctx.sendBroadcast(i2, null, opts);
            else ctx.sendBroadcast(i2);
        } catch (Throwable ignored) {}
    }

    public static void clear(IBinder expected){if(expected!=null)CONNECTION.clear(expected);}
    public static long generation(){return CONNECTION.generation();}

    public static IBinder getService() {
        IBinder b=CONNECTION.current();
        if(b!=null){
            if(b.pingBinder()&&CONNECTION.current()==b)return b;
            CONNECTION.clear(b);
        }
        return null;
    }

}
