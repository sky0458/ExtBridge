package com.extbridge.helper.sky0458.model;
/** Optional per-subsystem facts: unavailable observations do not replace cached values. */
public final class LocalMetricsFacts {
    public static final class Capacity {
        public final long total,available;
        public Capacity(long total,long available){this.total=total;this.available=available;}
    }
    public static final class Traffic {
        public final long timeMs,rx,tx;
        public Traffic(long timeMs,long rx,long tx){this.timeMs=timeMs;this.rx=rx;this.tx=tx;}
    }
}
