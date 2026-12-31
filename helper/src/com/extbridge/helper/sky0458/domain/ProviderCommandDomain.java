package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.ProviderReply;
import com.extbridge.helper.sky0458.repo.ProviderCommandRepository;
import java.util.function.Supplier;
/** Trusted-call precondition belongs to the Android controller before reading untrusted extras. */
public final class ProviderCommandDomain<B,C>{
    private final ProviderCommandRepository<B,C> repo;
    public ProviderCommandDomain(ProviderCommandRepository<B,C> repo){this.repo=repo;}
    public ProviderReply setBinder(C context,Supplier<B> readBinder){
        if(repo.stopping())return ProviderReply.DENIED;
        B binder=readBinder.get();
        if(!repo.matchesLiveDescriptor(binder))return ProviderReply.EMPTY;
        repo.installBinder(binder);
        repo.ensureStarted(context);
        repo.refresh(context);
        return ProviderReply.OK_WITH_PROCESS_TOKEN;
    }
    public ProviderReply syncState(C context){
        if(context!=null&&!repo.stopping()){
            repo.refresh(context);
            repo.broadcastSync(context);
        }
        return ProviderReply.OK;
    }
    public ProviderReply edgeCapture(Supplier<Boolean> readEntered){
        if(!repo.stopping())repo.edgeCapture(readEntered.get());
        return ProviderReply.OK;
    }
}
