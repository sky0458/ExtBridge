package com.extbridge.helper.sky0458.app;
import com.extbridge.helper.sky0458.BridgeClient;
import com.extbridge.helper.sky0458.domain.LegacyPollDomain;
import com.extbridge.helper.sky0458.repo.manager.LegacyBinderPollRepository;
import com.extbridge.helper.sky0458.service.LegacyPollService;
public final class LegacyPollGraph {
    private LegacyPollGraph(){}
    public static LegacyPollService<BridgeClient.Status,BridgeClient.TaskEntry,BridgeClient.SysStatus,BridgeClient.MirrorTelemetry> create(){
        return new LegacyPollService<>(new LegacyPollDomain<>(new LegacyBinderPollRepository()));
    }
}
