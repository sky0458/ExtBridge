package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.WirelessActivationDomain;
import com.extbridge.helper.sky0458.domain.PrivilegedActivationDomain;
import com.extbridge.helper.sky0458.model.ActivationProgress;

/** Composes route domains and common trusted Binder verification. Shell launch alone never implies connected. */
public final class ActivationFlowService {
    private final WirelessActivationDomain wireless;
    private final PrivilegedActivationDomain privileged;
    public ActivationFlowService(WirelessActivationDomain wireless,PrivilegedActivationDomain privileged){
        this.wireless=wireless;this.privileged=privileged;
    }
    public void pair(String host,int port,String code,String connect,int cPort,ActivationProgress progress){
        wireless.pair(host,port,code,connect,cPort,progress);
    }
    public void connect(String host,int port,ActivationProgress progress){wireless.connect(host,port,progress);}
    public void root(boolean auto,ActivationProgress progress){
        if(privileged.root(auto,progress))wireless.verify(1,progress,"Root 一键激活成功，ExtBridge 服务已就绪！");
    }
    public void shizuku(boolean auto,ActivationProgress progress){
        if(privileged.shizuku(auto,progress))wireless.verify(2,progress,"Shizuku 一键激活成功，ExtBridge 服务已就绪！");
    }
}
