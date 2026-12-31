package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.PairNotificationDomain;
public final class PairNotificationService<C>{
    private final PairNotificationDomain<C> domain;
    public PairNotificationService(PairNotificationDomain<C> domain){this.domain=domain;}
    public String text(CharSequence raw){return domain.text(raw);}
    public void keepProcessAlive(C ctx){domain.keepProcessAlive(ctx);}
    public boolean connected(){return domain.connected();}
}
