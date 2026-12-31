package com.extbridge.daemon.repo;
import com.extbridge.daemon.model.LegacySystemStatus;
import com.extbridge.daemon.model.LegacyTelemetryStatus;
public interface LegacySystemCommands {
    LegacySystemStatus status();
    boolean action(int act,int arg,String value);
    LegacyTelemetryStatus telemetry();
    boolean grantWidgetBind();
}
