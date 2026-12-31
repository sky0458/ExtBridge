package com.extbridge.daemon.service;
import com.extbridge.daemon.domain.InputRoutingDomain;
public final class InputRoutingService {
    private final InputRoutingDomain domain;
    public InputRoutingService(InputRoutingDomain domain){this.domain=domain;}
    public int mode(){return domain.mode();}
    public int count(){return domain.count();}
    public void setModeAndSync(int mode){domain.setModeAndSync(mode);}
    public void unbind(){domain.unbind();}
    public void sync(){domain.sync();}
    public void check(){domain.check();}
    public boolean cursorPresent(){return domain.cursorPresent();}
}
