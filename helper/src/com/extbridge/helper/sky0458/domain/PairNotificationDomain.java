package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.repo.PairNotificationRepository;
public final class PairNotificationDomain<C>{
    private final PairNotificationRepository<C> repo;
    public PairNotificationDomain(PairNotificationRepository<C> repo){this.repo=repo;}
    public String text(CharSequence raw){return raw==null?"":raw.toString().trim();}
    public void keepProcessAlive(C context){repo.keepProcessAlive(context);}
    public boolean connected(){return repo.connected();}
}
