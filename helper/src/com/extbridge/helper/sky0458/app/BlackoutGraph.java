package com.extbridge.helper.sky0458.app;
import com.extbridge.helper.sky0458.domain.BlackoutDomain;
import com.extbridge.helper.sky0458.repo.BlackoutRepository;
import com.extbridge.helper.sky0458.service.BlackoutService;
public final class BlackoutGraph {
    private BlackoutGraph(){}
    public static BlackoutService create(BlackoutRepository repo){return new BlackoutService(new BlackoutDomain(repo));}
}
