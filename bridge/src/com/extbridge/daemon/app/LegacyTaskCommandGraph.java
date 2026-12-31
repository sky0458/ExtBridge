package com.extbridge.daemon.app;
import com.extbridge.daemon.controller.*;
import com.extbridge.daemon.domain.LegacyTaskCommandDomain;
import com.extbridge.daemon.repo.LegacyTaskCommands;
import com.extbridge.daemon.service.LegacyTaskCommandService;
public final class LegacyTaskCommandGraph {
    private LegacyTaskCommandGraph(){}
    public static LegacyTaskWireController create(LegacyTaskCommands repo){
        return new LegacyTaskWireController(new LegacyTaskWireCodec(new LegacyTaskCommandService(new LegacyTaskCommandDomain(repo))));
    }
}
