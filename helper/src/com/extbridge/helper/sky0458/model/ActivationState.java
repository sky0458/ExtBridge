package com.extbridge.helper.sky0458.model;

public final class ActivationState {
    public enum Route { WIRELESS_PAIR, WIRELESS_CONNECT, NOTIFICATION_PAIR, ROOT, SHIZUKU }
    public enum Phase { IDLE, DISCOVERING, AWAITING_CODE, AWAITING_CONNECT, PAIRING, STARTING, VERIFYING,
        PAIRED_WAITING_CONNECT, CONNECTED, FAILED, CANCELLED }
    public final long epoch;
    public final Route route;
    public final Phase phase;
    public ActivationState(long epoch,Route route,Phase phase){this.epoch=epoch;this.route=route;this.phase=phase;}
    public boolean terminal(){return phase==Phase.PAIRED_WAITING_CONNECT||phase==Phase.CONNECTED||phase==Phase.FAILED||phase==Phase.CANCELLED;}
}
