package com.extbridge.daemon.service;
import com.extbridge.daemon.domain.MirrorTelemetryDomain;
import com.extbridge.daemon.model.LegacyTelemetryStatus;
public final class MirrorTelemetryService {
    private final MirrorTelemetryDomain domain;
    public MirrorTelemetryService(MirrorTelemetryDomain domain){this.domain=domain;}
    public LegacyTelemetryStatus status(){return domain.status();}
}
