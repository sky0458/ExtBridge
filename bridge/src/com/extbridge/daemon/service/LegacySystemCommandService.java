package com.extbridge.daemon.service;
import com.extbridge.daemon.model.*;
import com.extbridge.daemon.domain.LegacySystemCommandDomain;
public final class LegacySystemCommandService {
    private final LegacySystemCommandDomain domain;
    public LegacySystemCommandService(LegacySystemCommandDomain domain){this.domain=domain;}
    public LegacySystemStatus status(){return domain.status();}
    public boolean action(int act,int arg,String value){return domain.action(act,arg,value);}
    public LegacyTelemetryStatus telemetry(){return domain.telemetry();}
    public boolean grantWidgetBind(){return domain.grantWidgetBind();}
}
