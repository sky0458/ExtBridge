package com.extbridge.helper.sky0458.model;
public final class DiscoveryEndpoints {
    public final String pairingHost,connectHost;
    public final int pairingPort,connectPort;
    public DiscoveryEndpoints(String pairingHost,int pairingPort,String connectHost,int connectPort){
        this.pairingHost=pairingHost==null?"":pairingHost;this.pairingPort=pairingPort;
        this.connectHost=connectHost==null?"":connectHost;this.connectPort=connectPort;
    }
}
