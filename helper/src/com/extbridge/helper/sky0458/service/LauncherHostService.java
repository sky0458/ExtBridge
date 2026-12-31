package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.LauncherHostDomain;
import com.extbridge.helper.sky0458.model.LauncherHostState;
public final class LauncherHostService<H>{
    private final LauncherHostDomain<H> domain;private final Runnable changed;
    public LauncherHostService(LauncherHostDomain<H> d,Runnable changed){domain=d;this.changed=changed;}
    public LauncherHostState<H> state(){return domain.state();}
    public void set(H host,int id){domain.set(host,id);changed.run();}
    public void clear(H host){if(domain.clear(host))changed.run();}
}
