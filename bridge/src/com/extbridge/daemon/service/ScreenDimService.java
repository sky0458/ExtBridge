package com.extbridge.daemon.service;
import com.extbridge.daemon.domain.ScreenDimDomain;
public final class ScreenDimService {
    private final ScreenDimDomain domain;
    public ScreenDimService(ScreenDimDomain domain){this.domain=domain;}
    public boolean dimmed(){return domain.dimmed();}
    public boolean restorePending(){return domain.restorePending();}
    public boolean set(int arg){return domain.set(arg);}
    public void restoreOrphan(){domain.restoreOrphan();}
}
