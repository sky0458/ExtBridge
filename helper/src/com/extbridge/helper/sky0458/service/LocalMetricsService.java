package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.model.LocalMetricsSnapshot;
import com.extbridge.helper.sky0458.domain.LocalMetricsDomain;
public final class LocalMetricsService {
    private final LocalMetricsDomain domain;
    public LocalMetricsService(LocalMetricsDomain domain){this.domain=domain;}
    public static LocalMetricsSnapshot initial(){return LocalMetricsDomain.initial();}
    public LocalMetricsSnapshot sample(){return domain.sample();}
}
