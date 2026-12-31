package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.model.LocalMetricsFacts.*;
import com.extbridge.helper.sky0458.repo.LocalMetricsRepository;
/** Keep old defaults and units, distinguish observation attempted from a fresh result. */
public final class LocalMetricsDomain {
    private final LocalMetricsRepository repo;
    private long lastNetMs,lastRx=-1,lastTx=-1;
    private int memPct=50,storagePct=50,brightnessPct=50;
    private double memAvail,memTotal,storageAvail,storageTotal,rxRate,txRate,rxTotal;
    public LocalMetricsDomain(LocalMetricsRepository repo){this.repo=repo;}
    public static LocalMetricsSnapshot initial(){return new LocalMetricsSnapshot(50,0,0,50,0,0,50,0,0,0,false);}
    public synchronized LocalMetricsSnapshot sample(){
        try{
            Capacity c=repo.memory();
            if(c!=null){
                long used=Math.max(0L,c.total-c.available);
                memPct=c.total>0?Math.round(used*100f/c.total):50;
                memAvail=c.available/(1024.0*1024*1024);
                memTotal=c.total/(1024.0*1024*1024);
            }
        }catch(Throwable ignored){}
        try{
            Traffic t=repo.traffic();
            if(t!=null&&t.rx>=0&&t.tx>=0){
                if(lastNetMs>0&&lastRx>=0&&lastTx>=0&&t.timeMs>lastNetMs){
                    double sec=(t.timeMs-lastNetMs)/1000.0;
                    rxRate=Math.max(0.0,(t.rx-lastRx)/sec);
                    txRate=Math.max(0.0,(t.tx-lastTx)/sec);
                }
                rxTotal=t.rx/(1024.0*1024);
                lastNetMs=t.timeMs;lastRx=t.rx;lastTx=t.tx;
            }
        }catch(Throwable ignored){}
        try{
            Capacity c=repo.storage();
            if(c!=null){
                long used=Math.max(0L,c.total-c.available);
                storagePct=c.total>0?Math.round(used*100f/c.total):50;
                storageAvail=c.available/(1024.0*1024*1024);
                storageTotal=c.total/(1024.0*1024*1024);
                int br=repo.brightness();
                brightnessPct=Math.max(1,Math.min(100,Math.round(br*100f/255f)));
            }
        }catch(Throwable ignored){}
        return new LocalMetricsSnapshot(memPct,memAvail,memTotal,storagePct,storageAvail,storageTotal,brightnessPct,rxRate,txRate,rxTotal,true);
    }
}
