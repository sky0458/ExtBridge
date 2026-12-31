package com.extbridge.helper.sky0458.app;
import com.extbridge.helper.sky0458.domain.LegacyOverlayDomain;
import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.repo.LegacyOverlayRepository;
import com.extbridge.helper.sky0458.service.LegacyOverlayService;
public final class LegacyOverlayGraph {
    private LegacyOverlayGraph(){}
    public static <S extends LegacyStatusRecord,T extends LegacyTaskRecord,Y extends LegacySystemRecord,M extends LegacyTelemetryRecord> LegacyOverlayService<S,T,Y,M> create(LegacyOverlayRepository<S,T,Y,M> repo){
        return new LegacyOverlayService<>(new LegacyOverlayDomain<>(repo));
    }
}
