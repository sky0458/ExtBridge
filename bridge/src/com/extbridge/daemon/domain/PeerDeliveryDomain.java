package com.extbridge.daemon.domain;
/** Original daemon push/need-binder throttles, independent from Android Binder handles. */
public final class PeerDeliveryDomain {
    private volatile long lastAttempt,lastNeed;
    public boolean admitPush(long now,boolean force){if(!force&&now-lastAttempt<700L)return false;lastAttempt=now;return true;}
    public boolean admitNeed(long now){if(now-lastNeed<500L)return false;lastNeed=now;return true;}
    public long lastAttempt(){return lastAttempt;}
}
