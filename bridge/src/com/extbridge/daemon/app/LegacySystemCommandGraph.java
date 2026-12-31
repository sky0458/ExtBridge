package com.extbridge.daemon.app;
import com.extbridge.daemon.controller.*;
import com.extbridge.daemon.domain.LegacySystemCommandDomain;
import com.extbridge.daemon.repo.LegacySystemCommands;
import com.extbridge.daemon.service.LegacySystemCommandService;
public final class LegacySystemCommandGraph {
    private LegacySystemCommandGraph(){}
    public static LegacySystemWireController create(LegacySystemCommands repo){
        return new LegacySystemWireController(new LegacySystemWireCodec(new LegacySystemCommandService(new LegacySystemCommandDomain(repo))));
    }
}
