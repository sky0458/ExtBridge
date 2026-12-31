package com.extbridge.helper.sky0458.repo;
import com.extbridge.helper.sky0458.model.LegacyPollTypes.Status;
import java.util.List;
public interface LegacyPollRepository<S extends Status,T,Y,M> {
    S status();
    List<T> tasks();
    Y system();
    M telemetry();
}
