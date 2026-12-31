package com.extbridge.helper.sky0458.repo.manager.activation;
import java.net.*;
import java.util.Enumeration;
import com.extbridge.helper.sky0458.repo.LocalAddressesRepository;
/** Enumerates only local interfaces; domain validates numeric form before parsing. */
public final class LocalNetworkRepository implements LocalAddressesRepository {
    @Override public String localIpv4(){return getLocalIpv4();}
    @Override public boolean ownsNumericAddress(String address){
        try{return isLocalDeviceAddress(InetAddress.getByName(address));}catch(Throwable denied){return false;}
    }
    public static boolean isLocalDeviceAddress(InetAddress addr) {
        if (addr == null) return false;
        if (addr.isLoopbackAddress()) return true;
        try {
            if (NetworkInterface.getByInetAddress(addr) != null) return true;
        } catch (Throwable ignored) {}
        String ip = addr.getHostAddress();
        if (ip != null && ip.contains("%")) {
            ip = ip.substring(0, ip.indexOf('%'));
        }
        return ip != null && ip.equals(getLocalIpv4());
    }

    public static String getLocalIpv4() {
        String best = null;
        String fallback = null;
        try {
            Enumeration<NetworkInterface> ifaces = NetworkInterface.getNetworkInterfaces();
            while (ifaces != null && ifaces.hasMoreElements()) {
                NetworkInterface nif = ifaces.nextElement();
                if (!nif.isUp() || nif.isLoopback()) continue;
                String name = nif.getName() == null ? "" : nif.getName().toLowerCase();
                if (name.startsWith("tun") || name.startsWith("utun") || name.startsWith("ppp")
                        || name.startsWith("dummy")) continue;
                Enumeration<InetAddress> addrs = nif.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress a = addrs.nextElement();
                    if (a instanceof Inet4Address && !a.isLoopbackAddress()) {
                        String ip = a.getHostAddress();
                        if (name.startsWith("wlan") || name.startsWith("ap") || name.startsWith("eth")) {
                            return ip;
                        }
                        if (!name.startsWith("rmnet") && !name.startsWith("ccmni")) {
                            if (best == null) best = ip;
                        } else if (fallback == null) {
                            fallback = ip;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}
        if (best != null) return best;
        if (fallback != null) return fallback;
        return "127.0.0.1";
    }

}
