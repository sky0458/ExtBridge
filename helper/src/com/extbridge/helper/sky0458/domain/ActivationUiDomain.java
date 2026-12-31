package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.DiscoveryEndpoints;
import com.extbridge.helper.sky0458.repo.ActivationUiRepository;
public final class ActivationUiDomain<C>{
    private final ActivationUiRepository<C> repo;
    public ActivationUiDomain(ActivationUiRepository<C> repo){this.repo=repo;}
    public C applicationContext(C c){return repo.applicationContext(c);}
    public void post(Runnable r){repo.post(r);}
    public void logFailure(String tag,String message){repo.logFailure(tag,message);}
    public int userId(){return repo.userId();}
    public void show(C c,String s,DiscoveryEndpoints e){repo.show(c,s,e);}
    public void cancel(C c){repo.cancel(c);}
}
