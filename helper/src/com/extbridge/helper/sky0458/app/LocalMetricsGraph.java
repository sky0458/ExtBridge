package com.extbridge.helper.sky0458.app;
import android.content.Context;
import com.extbridge.helper.sky0458.domain.LocalMetricsDomain;
import com.extbridge.helper.sky0458.repo.manager.AndroidLocalMetricsRepository;
import com.extbridge.helper.sky0458.service.LocalMetricsService;
public final class LocalMetricsGraph {
    private LocalMetricsGraph(){}
    public static LocalMetricsService create(Context ctx){return new LocalMetricsService(new LocalMetricsDomain(new AndroidLocalMetricsRepository(ctx)));}
}
