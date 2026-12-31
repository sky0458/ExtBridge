package com.extbridge.daemon.domain;
import com.extbridge.daemon.model.*;
import com.extbridge.daemon.repo.LegacySystemCommands;
public final class LegacySystemCommandDomain {
    private final LegacySystemCommands repo;
    public LegacySystemCommandDomain(LegacySystemCommands repo){this.repo=repo;}
    public LegacySystemStatus status(){return repo.status();}
    public boolean action(int act,int arg,String value){return repo.action(act,arg,value);}
    public LegacyTelemetryStatus telemetry(){return repo.telemetry();}
    public boolean grantWidgetBind(){return repo.grantWidgetBind();}
}
