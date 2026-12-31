package com.extbridge.helper.sky0458.repo.manager;
import android.app.ActivityManager;
import android.content.Context;
import android.net.TrafficStats;
import android.os.Environment;
import android.os.StatFs;
import android.os.SystemClock;
import android.provider.Settings;
import com.extbridge.helper.sky0458.model.LocalMetricsFacts.*;
import com.extbridge.helper.sky0458.repo.LocalMetricsRepository;
public final class AndroidLocalMetricsRepository implements LocalMetricsRepository {
    private final Context context;
    public AndroidLocalMetricsRepository(Context context){this.context=context;}
    public Capacity memory(){
        ActivityManager am=(ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE);
        if(am==null)return null;
        ActivityManager.MemoryInfo mi=new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        return new Capacity(mi.totalMem,mi.availMem);
    }
    public Traffic traffic(){
        long nowMs=SystemClock.elapsedRealtime();
        long rx=TrafficStats.getTotalRxBytes(),tx=TrafficStats.getTotalTxBytes();
        return new Traffic(nowMs,rx,tx);
    }
    public Capacity storage(){
        StatFs sf=new StatFs(Environment.getDataDirectory().getPath());
        return new Capacity(sf.getTotalBytes(),sf.getAvailableBytes());
    }
    public int brightness(){return Settings.System.getInt(context.getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,128);}
}
