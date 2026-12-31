package com.extbridge.daemon.repo.manager;
import android.net.*;
import android.os.SystemClock;
import java.io.*;
import java.util.function.*;
/** Owns the one local abstract socket, authenticating peer before any shutdown command. */
public final class AndroidDaemonControlServer{
    public static final String CTL_SOCKET_NAME="com.extbridge.daemon.sky0458.ctl";
    private final IntPredicate trustedServer,trustedCaller;
    private final BooleanSupplier shuttingDown;
    private final Runnable shutdown,needBinder;
    private LocalServerSocket server;
    public AndroidDaemonControlServer(IntPredicate server,IntPredicate caller,BooleanSupplier shuttingDown,Runnable shutdown,Runnable needBinder){
        trustedServer=server;trustedCaller=caller;this.shuttingDown=shuttingDown;this.shutdown=shutdown;this.needBinder=needBinder;
    }
    public void stopTrusted(){
                LocalSocket client = null;
                try {
                    client = new LocalSocket();
                    client.connect(new LocalSocketAddress(CTL_SOCKET_NAME, LocalSocketAddress.Namespace.ABSTRACT));
                    android.net.Credentials peer = client.getPeerCredentials();
                    if (peer != null && trustedServer.test(peer.getUid())) {
                        client.setSoTimeout(6500);
                        client.getOutputStream().write("SHUTDOWN\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
                        client.getOutputStream().flush();
                        new BufferedReader(new InputStreamReader(client.getInputStream())).readLine();
                    }
                } catch (Throwable ignored) {
                } finally {
                    if (client != null) {
                        try { client.close(); } catch (Throwable ignored) {}
                    }
                }

    }
    public boolean officialDaemonPresent() {
        try (LocalSocket socket = new LocalSocket()) {
            socket.connect(new LocalSocketAddress("com.extbridge.daemon.ctl", LocalSocketAddress.Namespace.ABSTRACT));
            return true; // No command sent; do not interfere with upstream.
        } catch (java.io.IOException unavailable) { return false; }
    }
    public boolean start() {
        for (int attempt = 0; attempt < 20; attempt++) {
            try {
                server = new LocalServerSocket(CTL_SOCKET_NAME);
                break;
            } catch (Throwable bindBusy) {
                LocalSocket client = null;
                boolean untrustedSquatter = false;
                try {
                    client = new LocalSocket();
                    client.connect(new LocalSocketAddress(CTL_SOCKET_NAME, LocalSocketAddress.Namespace.ABSTRACT));
                    android.net.Credentials peer = client.getPeerCredentials();
                    if (peer == null || !trustedServer.test(peer.getUid())) {
                        System.err.println("EXTBRIDGE_CTL_SQUATTER_REJECTED peerUid=" + (peer == null ? -1 : peer.getUid()));
                        untrustedSquatter = true;
                    } else {
                        client.setSoTimeout(4500);
                        client.getOutputStream().write("SHUTDOWN\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
                        client.getOutputStream().flush();
                        BufferedReader r = new BufferedReader(new InputStreamReader(client.getInputStream()));
                        r.readLine();
                    }
                } catch (Throwable ignored) {
                } finally {
                    if (client != null) {
                        try { client.close(); } catch (Throwable ignored) {}
                    }
                }
                if (untrustedSquatter) {
                    return false;
                }
                SystemClock.sleep(200);
            }
        }
        if (server == null) return false;
        Thread ctlThread = new Thread(() -> {
            while (!shuttingDown.getAsBoolean() && server != null) {
                LocalSocket sock = null;
                try {
                    sock = server.accept();
                    sock.setSoTimeout(1500);
                    android.net.Credentials cred = sock.getPeerCredentials();
                    if (cred == null || !trustedCaller.test(cred.getUid())) {
                        continue;
                    }
                    BufferedReader br = new BufferedReader(new InputStreamReader(sock.getInputStream()));
                    String cmd = br.readLine();
                    if ("SHUTDOWN".equals(cmd)) {
                        try { shutdown.run(); } catch (Throwable ignored) {}
                        try {
                            sock.getOutputStream().write("DONE\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
                            sock.getOutputStream().flush();
                        } catch (Throwable ignored) {}
                        try { server.close(); } catch (Throwable ignored) {}
                        try { sock.close(); } catch (Throwable ignored) {}
                        SystemClock.sleep(40);
                        System.exit(0);
                        return;
                    } else if ("NEED_BINDER".equals(cmd)) {
                        needBinder.run();
                        try {
                            sock.getOutputStream().write("OK\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
                            sock.getOutputStream().flush();
                        } catch (Throwable ignored) {}
                    }
                } catch (Throwable ignored) {
                    if (shuttingDown.getAsBoolean()) break;
                } finally {
                    if (sock != null) {
                        try { sock.close(); } catch (Throwable ignored) {}
                    }
                }
            }
        }, "ExtCtlSocket");
        ctlThread.setDaemon(true);
        ctlThread.start();
        return true;
    }
}
