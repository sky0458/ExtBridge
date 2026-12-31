package com.extbridge.helper.sky0458.repo.manager.activation;
import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import java.net.InetAddress;
import java.util.ArrayDeque;
import com.extbridge.helper.sky0458.model.DiscoveryEndpoints;
import com.extbridge.helper.sky0458.repo.DiscoveryRepository;
/** Android mDNS/resolve queue and multicast lock owner. Epoch guards old callbacks. */
public final class MdnsDiscoveryRepository implements DiscoveryRepository {
    private static final String TAG="ExtBridgeAdb",SERVICE_PAIRING="_adb-tls-pairing._tcp.",SERVICE_CONNECT="_adb-tls-connect._tcp.";
    private final Context appCtx;
    private final Handler sMain=new Handler(Looper.getMainLooper());
    private static final class Mutable {String pairingHost="",connectHost="";int pairingPort,connectPort;}
    public MdnsDiscoveryRepository(Context ctx){appCtx=ctx.getApplicationContext();}
    private String sActivePairSvcName = "";
    private String sActiveConnSvcName = "";

    private NsdManager sNsd;
    private volatile long sDiscoveryEpoch;
    private NsdManager.DiscoveryListener sPairDisc;
    private NsdManager.DiscoveryListener sConnDisc;
    private WifiManager.MulticastLock sMcastLock;
    private final Mutable sDiscState = new Mutable();
    private final ArrayDeque<NsdServiceInfo> sResolveQueue = new ArrayDeque<>();
    private boolean sResolving = false;
    private volatile java.util.function.Consumer<DiscoveryEndpoints> sDiscListener;
    @Override public synchronized DiscoveryEndpoints snapshot(){
        return new DiscoveryEndpoints(sDiscState.pairingHost,sDiscState.pairingPort,sDiscState.connectHost,sDiscState.connectPort);
    }
    @Override public synchronized boolean started(){return sNsd!=null;}
    @Override public synchronized void clearObserver(){sDiscListener=null;}

    @Override public synchronized void start(java.util.function.Consumer<DiscoveryEndpoints> listener) {
        sDiscListener = listener;
        if (sNsd != null) {
            notifyDiscListener();
            return;
        }
        try {
            WifiManager wm = (WifiManager) appCtx.getSystemService(Context.WIFI_SERVICE);
            if (wm != null && sMcastLock == null) {
                sMcastLock = wm.createMulticastLock("extbridge_mdns");
                sMcastLock.setReferenceCounted(false);
                sMcastLock.acquire();
            }
        } catch (Throwable t) {
            Log.w(TAG, "MulticastLock unavailable", t);
        }

        try {
            sNsd = (NsdManager) appCtx.getSystemService(Context.NSD_SERVICE);
            if(sNsd==null){stop();return;}
            long epoch=++sDiscoveryEpoch;
            sDiscState.pairingHost="";sDiscState.pairingPort=0;sDiscState.connectHost="";sDiscState.connectPort=0;
            sActivePairSvcName="";sActiveConnSvcName="";
            sPairDisc = makeDiscoveryListener(true,epoch);
            sConnDisc = makeDiscoveryListener(false,epoch);
            sNsd.discoverServices(SERVICE_PAIRING, NsdManager.PROTOCOL_DNS_SD, sPairDisc);
            sNsd.discoverServices(SERVICE_CONNECT, NsdManager.PROTOCOL_DNS_SD, sConnDisc);
        } catch (Throwable t) {
            Log.e(TAG,"startDiscovery failed: "+t.getClass().getSimpleName());
            stop();
        }
    }

    @Override public synchronized void stop() {
        ++sDiscoveryEpoch;
        sDiscListener = null;
        sDiscState.pairingHost="";sDiscState.pairingPort=0;sDiscState.connectHost="";sDiscState.connectPort=0;
        sActivePairSvcName="";sActiveConnSvcName="";
        if (sNsd != null) {
            try { if (sPairDisc != null) sNsd.stopServiceDiscovery(sPairDisc); } catch (Throwable ignored) {}
            try { if (sConnDisc != null) sNsd.stopServiceDiscovery(sConnDisc); } catch (Throwable ignored) {}
        }
        sPairDisc = null;
        sConnDisc = null;
        sNsd = null;
        synchronized (sResolveQueue) {
            sResolveQueue.clear();
            sResolving = false;
        }
        if (sMcastLock != null) {
            try { if (sMcastLock.isHeld()) sMcastLock.release(); } catch (Throwable ignored) {}
            sMcastLock = null;
        }
    }

    private NsdManager.DiscoveryListener makeDiscoveryListener(final boolean isPairing,final long epoch) {
        return new NsdManager.DiscoveryListener() {
            @Override public void onDiscoveryStarted(String regType) {}
            @Override public void onStartDiscoveryFailed(String serviceType, int errorCode) {}
            @Override public void onStopDiscoveryFailed(String serviceType, int errorCode) {}
            @Override public void onDiscoveryStopped(String serviceType) {}

            @Override
            public void onServiceFound(NsdServiceInfo serviceInfo) {
                if(epoch==sDiscoveryEpoch)enqueueResolve(serviceInfo,epoch);
            }

            @Override
            public void onServiceLost(NsdServiceInfo serviceInfo) {
                String lostName = (serviceInfo != null && serviceInfo.getServiceName() != null)
                        ? serviceInfo.getServiceName() : "";
                synchronized (MdnsDiscoveryRepository.this) {
                    if(epoch!=sDiscoveryEpoch)return;
                    if (isPairing) {
                        if (lostName.isEmpty() || sActivePairSvcName.isEmpty() || lostName.equals(sActivePairSvcName)) {
                            sDiscState.pairingPort = 0;
                            sActivePairSvcName = "";
                            notifyDiscListener();
                        }
                    } else {
                        if (lostName.isEmpty() || sActiveConnSvcName.isEmpty() || lostName.equals(sActiveConnSvcName)) {
                            sDiscState.connectPort = 0;
                            sActiveConnSvcName = "";
                            notifyDiscListener();
                        }
                    }
                }
            }
        };
    }

    private void enqueueResolve(NsdServiceInfo info,long epoch) {
        synchronized (sResolveQueue) {
            if(epoch!=sDiscoveryEpoch)return;
            sResolveQueue.addLast(info);
            pumpResolveLocked(epoch);
        }
    }

    @SuppressWarnings("deprecation")
    private void pumpResolveLocked(long epoch) {
        if(epoch!=sDiscoveryEpoch)return;
        if (sResolving || sResolveQueue.isEmpty() || sNsd == null) return;
        final NsdServiceInfo next = sResolveQueue.pollFirst();
        if (next == null) return;
        sResolving = true;
        try {
            sNsd.resolveService(next, new NsdManager.ResolveListener() {
                @Override
                public void onResolveFailed(NsdServiceInfo serviceInfo, int errorCode) {
                    synchronized (sResolveQueue) {
                        if(epoch!=sDiscoveryEpoch)return;
                        sResolving = false;
                        pumpResolveLocked(epoch);
                    }
                }

                @Override
                public void onServiceResolved(NsdServiceInfo resolved) {
                    handleResolved(resolved,epoch);
                    synchronized (sResolveQueue) {
                        if(epoch!=sDiscoveryEpoch)return;
                        sResolving = false;
                        pumpResolveLocked(epoch);
                    }
                }
            });
        } catch (Throwable t) {
            if(epoch==sDiscoveryEpoch){sResolving = false;pumpResolveLocked(epoch);}
        }
    }

    private void handleResolved(NsdServiceInfo resolved,long epoch) {
        if(epoch!=sDiscoveryEpoch||resolved==null)return;
        String type = resolved.getServiceType();
        if (type == null) type = "";
        InetAddress addr = resolved.getHost();
        if (!LocalNetworkRepository.isLocalDeviceAddress(addr)) return;
        String host = addr != null ? addr.getHostAddress() : "";
        if (host != null && host.contains("%")) {
            host = host.substring(0, host.indexOf('%'));
        }
        if (host != null && host.contains(":") && !host.startsWith("[")) {
            // Prefer local IPv4 for adb connect/pair when link-local IPv6 scope was stripped
            host=LocalNetworkRepository.getLocalIpv4();
        }
        int port = resolved.getPort();
        if (port <= 0) return;
        String svcName = resolved.getServiceName() != null ? resolved.getServiceName() : "";

        synchronized (MdnsDiscoveryRepository.this) {
            if(epoch!=sDiscoveryEpoch)return;
            if (type.contains("pairing")) {
                sDiscState.pairingHost = host != null ? host : "";
                sDiscState.pairingPort = port;
                sActivePairSvcName = svcName;
            } else if (type.contains("connect")) {
                sDiscState.connectHost = host != null ? host : "";
                sDiscState.connectPort = port;
                sActiveConnSvcName = svcName;
            }
            notifyDiscListener();
        }
    }

    private void notifyDiscListener() {
        final java.util.function.Consumer<DiscoveryEndpoints> l = sDiscListener;
        if (l == null) return;
        final DiscoveryEndpoints snap=snapshot();
        final long epoch=sDiscoveryEpoch;
        sMain.post(() -> {if(epoch==sDiscoveryEpoch&&sDiscListener==l)l.accept(snap);});
    }

}
