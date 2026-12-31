package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.model.ProviderReply;
import com.extbridge.helper.sky0458.domain.ProviderCommandDomain;
import java.util.function.Supplier;
public final class ProviderCommandService<B,C>{
    private final ProviderCommandDomain<B,C> domain;
    public ProviderCommandService(ProviderCommandDomain<B,C> domain){this.domain=domain;}
    public ProviderReply setBinder(C context,Supplier<B> binder){return domain.setBinder(context,binder);}
    public ProviderReply syncState(C context){return domain.syncState(context);}
    public ProviderReply edgeCapture(Supplier<Boolean> entered){return domain.edgeCapture(entered);}
}
