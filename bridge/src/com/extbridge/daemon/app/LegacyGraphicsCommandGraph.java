package com.extbridge.daemon.app;
import android.hardware.HardwareBuffer;
import com.extbridge.daemon.controller.*;
import com.extbridge.daemon.domain.LegacyGraphicsCommandDomain;
import com.extbridge.daemon.repo.LegacyGraphicsCommands;
import com.extbridge.daemon.service.LegacyGraphicsCommandService;
public final class LegacyGraphicsCommandGraph {
    private LegacyGraphicsCommandGraph(){}
    public static LegacyGraphicsWireController create(LegacyGraphicsCommands<HardwareBuffer> repo){
        return new LegacyGraphicsWireController(new LegacyGraphicsWireCodec<>(new LegacyGraphicsCommandService<>(new LegacyGraphicsCommandDomain<>(repo))));
    }
}
