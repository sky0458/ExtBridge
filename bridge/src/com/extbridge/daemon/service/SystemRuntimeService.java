package com.extbridge.daemon.service;
import com.extbridge.daemon.domain.SystemRuntimeDomain;
import com.extbridge.daemon.model.LegacySystemStatus;
public final class SystemRuntimeService {
    private final SystemRuntimeDomain domain;
    public SystemRuntimeService(SystemRuntimeDomain domain){this.domain=domain;}
    public LegacySystemStatus status(){return domain.status();}
    public String bluetoothName(){return domain.bluetoothName();}
    public boolean action(int act,int arg,String str){return domain.action(act,arg,str);}
    public boolean grantWidget(){return domain.grantWidget();}
}
