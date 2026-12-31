package com.extbridge.helper.sky0458.repo.manager;
import com.extbridge.helper.sky0458.BridgeClient;
import com.extbridge.helper.sky0458.repo.LegacyPollRepository;
import java.util.List;
/** Compatibility adapter; old raw Parcel serialization stays in BridgeClient. */
public final class LegacyBinderPollRepository implements LegacyPollRepository<BridgeClient.Status,BridgeClient.TaskEntry,BridgeClient.SysStatus,BridgeClient.MirrorTelemetry> {
    public BridgeClient.Status status(){return BridgeClient.getStatus();}
    public List<BridgeClient.TaskEntry> tasks(){return BridgeClient.getTasks();}
    public BridgeClient.SysStatus system(){return BridgeClient.getSysStatus();}
    public BridgeClient.MirrorTelemetry telemetry(){return BridgeClient.getMirrorTelemetry();}
}
