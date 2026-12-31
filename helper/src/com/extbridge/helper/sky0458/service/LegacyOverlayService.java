package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.LegacyOverlayDomain;
import com.extbridge.helper.sky0458.model.*;
import java.util.List;
public final class LegacyOverlayService<S extends LegacyStatusRecord,T extends LegacyTaskRecord,Y extends LegacySystemRecord,M extends LegacyTelemetryRecord> {
    private final LegacyOverlayDomain<S,T,Y,M> domain;
    public LegacyOverlayService(LegacyOverlayDomain<S,T,Y,M> domain){this.domain=domain;}
    public static int computeOverlayDpi(LegacyStatusRecord st){return LegacyOverlayDomain.computeOverlayDpi(st);}
    public void apply(S st,List<T> tasks,Y system,M telemetry){domain.apply(st,tasks,system,telemetry);}
}
