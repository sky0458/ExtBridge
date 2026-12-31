package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.model.LegacyPollTypes.*;
import com.extbridge.helper.sky0458.domain.LegacyPollDomain;
public final class LegacyPollService<S extends Status,T,Y,M> {
    private final LegacyPollDomain<S,T,Y,M> domain;
    public LegacyPollService(LegacyPollDomain<S,T,Y,M> domain){this.domain=domain;}
    public Poll<S,T,Y,M> read(Y lastSystem,M lastTelemetry){return domain.read(lastSystem,lastTelemetry);}
}
