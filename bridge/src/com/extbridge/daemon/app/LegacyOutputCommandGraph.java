package com.extbridge.daemon.app;

import com.extbridge.daemon.controller.LegacyOutputWireCodec;
import com.extbridge.daemon.controller.LegacyOutputWireController;
import com.extbridge.daemon.domain.LegacyOutputCommandDomain;
import com.extbridge.daemon.repo.LegacyOutputCommands;
import com.extbridge.daemon.service.LegacyOutputCommandService;
public final class LegacyOutputCommandGraph {
    private LegacyOutputCommandGraph(){}
    public static LegacyOutputWireController create(LegacyOutputCommands repo){
        return new LegacyOutputWireController(new LegacyOutputWireCodec(new LegacyOutputCommandService(new LegacyOutputCommandDomain(repo))));
    }
}
