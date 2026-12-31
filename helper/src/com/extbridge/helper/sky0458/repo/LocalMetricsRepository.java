package com.extbridge.helper.sky0458.repo;
import com.extbridge.helper.sky0458.model.LocalMetricsFacts.*;
public interface LocalMetricsRepository {
    Capacity memory();
    Traffic traffic();
    Capacity storage();
    int brightness();
}
