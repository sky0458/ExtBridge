package com.extbridge.helper.sky0458.model;
public final class LocalMetricsSnapshot {
    public final int memPct,storagePct,brightnessPct;
    public final double memAvailGb,memTotalGb,storageAvailGb,storageTotalGb,rxRate,txRate,rxTotalMb;
    public final boolean sampled;
    public LocalMetricsSnapshot(int memPct,double memAvailGb,double memTotalGb,int storagePct,double storageAvailGb,double storageTotalGb,
                                int brightnessPct,double rxRate,double txRate,double rxTotalMb,boolean sampled){
        this.memPct=memPct;this.memAvailGb=memAvailGb;this.memTotalGb=memTotalGb;
        this.storagePct=storagePct;this.storageAvailGb=storageAvailGb;this.storageTotalGb=storageTotalGb;
        this.brightnessPct=brightnessPct;this.rxRate=rxRate;this.txRate=txRate;this.rxTotalMb=rxTotalMb;this.sampled=sampled;
    }
}
