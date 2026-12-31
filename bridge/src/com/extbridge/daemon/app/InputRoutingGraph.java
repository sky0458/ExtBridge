package com.extbridge.daemon.app;
import com.extbridge.daemon.repo.InputRoutingRepository;
import com.extbridge.daemon.domain.InputRoutingDomain;
import com.extbridge.daemon.service.InputRoutingService;
public final class InputRoutingGraph{
    private InputRoutingGraph(){}
    public static InputRoutingService create(InputRoutingRepository repo){return new InputRoutingService(new InputRoutingDomain(repo));}
}
