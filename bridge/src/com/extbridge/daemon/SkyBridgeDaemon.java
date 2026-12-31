package com.extbridge.daemon;
/** Stable app_process entry; all actual startup composition is owned by DaemonApplication. */
public final class SkyBridgeDaemon {
    private SkyBridgeDaemon(){}
    public static void main(String[] args){com.extbridge.daemon.app.DaemonApplication.main(args);}
}
