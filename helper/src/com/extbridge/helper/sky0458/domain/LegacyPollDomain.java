package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.LegacyPollTypes.*;
import com.extbridge.helper.sky0458.repo.LegacyPollRepository;
import java.util.List;
public final class LegacyPollDomain<S extends Status,T,Y,M> {
    private final LegacyPollRepository<S,T,Y,M> repo;
    public LegacyPollDomain(LegacyPollRepository<S,T,Y,M> repo){this.repo=repo;}
    public Poll<S,T,Y,M> read(Y lastSystem,M lastTelemetry){
        S s=repo.status();
        List<T> tasks=s.connected&&s.mirrorMode==0&&s.vdId>0?repo.tasks():null;
        boolean side=s.connected&&s.mirrorMode==1&&s.sideVdId>0;
        boolean sys=s.connected&&(s.vdId>0||side);
        return new Poll<>(s,tasks,sys?repo.system():lastSystem,side?repo.telemetry():lastTelemetry,side);
    }
}
