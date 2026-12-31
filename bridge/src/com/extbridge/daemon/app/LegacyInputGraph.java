package com.extbridge.daemon.app;

import com.extbridge.daemon.controller.LegacyInputWireCodec;
import com.extbridge.daemon.controller.LegacyInputWireController;
import com.extbridge.daemon.domain.LegacyInputDomain;
import com.extbridge.daemon.repo.LegacyInputCommands;
import com.extbridge.daemon.service.LegacyInputService;
public final class LegacyInputGraph {
    private LegacyInputGraph(){}
    public static LegacyInputWireController create(LegacyInputCommands repo){
        return new LegacyInputWireController(new LegacyInputWireCodec(new LegacyInputService(new LegacyInputDomain(repo))));
    }
}
