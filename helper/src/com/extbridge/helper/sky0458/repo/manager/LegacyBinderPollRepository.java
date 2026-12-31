package com.extbridge.helper.sky0458.repo.manager;
import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.repo.LegacyPollRepository;
import java.util.List;
import java.util.function.Supplier;
/** Compatibility factories preserve existing UI types; repository owns all Parcel access. */
public final class LegacyBinderPollRepository<S extends LegacyStatusRecord,T extends LegacyTaskRecord,Y extends LegacySystemRecord,M extends LegacyTelemetryRecord> implements LegacyPollRepository<S,T,Y,M> {
    private final Supplier<S> status;
    private final Supplier<List<T>> task;
    private final Supplier<Y> sys;
    private final Supplier<M> telemetry;
    public LegacyBinderPollRepository(Supplier<S> status,Supplier<List<T>> task,Supplier<Y> sys,Supplier<M> telemetry){
        this.status=status;this.task=task;this.sys=sys;this.telemetry=telemetry;
    }
    public S status(){return status.get();}
    public List<T> tasks(){return task.get();}
    public Y system(){return sys.get();}
    public M telemetry(){return telemetry.get();}
}
