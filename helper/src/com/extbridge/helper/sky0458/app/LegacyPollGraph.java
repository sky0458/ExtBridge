package com.extbridge.helper.sky0458.app;
import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.domain.LegacyPollDomain;
import com.extbridge.helper.sky0458.repo.manager.LegacyBinderPollRepository;
import com.extbridge.helper.sky0458.service.LegacyPollService;
import java.util.function.Supplier;
public final class LegacyPollGraph {
    private LegacyPollGraph(){}
    public static <S extends LegacyStatusRecord,T extends LegacyTaskRecord,Y extends LegacySystemRecord,M extends LegacyTelemetryRecord> LegacyPollService<S,T,Y,M> create(Supplier<S> status,Supplier<T> task,Supplier<Y> sys,Supplier<M> telemetry){
        return new LegacyPollService<>(new LegacyPollDomain<>(new LegacyBinderPollRepository<>(()->com.extbridge.helper.sky0458.repo.manager.LegacyStatusRepository.read(status.get()),
                ()->com.extbridge.helper.sky0458.repo.manager.LegacyTaskWireRepository.getTasks(task),
                ()->com.extbridge.helper.sky0458.repo.manager.LegacySystemWireRepository.getSysStatus(sys.get()),
                ()->com.extbridge.helper.sky0458.repo.manager.LegacySystemWireRepository.getMirrorTelemetry(telemetry.get()))));
    }
}
