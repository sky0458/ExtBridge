package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.NavigationDomain;
import java.util.function.IntConsumer;
public final class NavigationService<C>{
    private final NavigationDomain<C> domain;
    public NavigationService(NavigationDomain<C> domain){this.domain=domain;}
    public C context(){return domain.context();}
    public boolean running(){return domain.running();}
    public void observe(Runnable r){domain.observe(r);}
    public void connect(C c,IntConsumer action){domain.connect(c,action);}
    public void disconnect(){domain.disconnect();}
    public void action(int code){domain.action(code);}
}
