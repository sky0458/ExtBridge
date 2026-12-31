package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.ActivationUtilityDomain;
import com.extbridge.helper.sky0458.model.PairingInput;
public final class ActivationUtilityService<C> {
    private final ActivationUtilityDomain<C> domain;
    public ActivationUtilityService(ActivationUtilityDomain<C> domain){this.domain=domain;}
    public boolean nativeAdbAvailable(C context){return domain.nativeAdbAvailable(context);}
    public void stopPrivateAdb(C context){domain.stopPrivateAdb(context);}
    public String buildPcAdbCommand(){return domain.buildPcAdbCommand();}
    public String buildDaemonBootstrapScript(String staged,String sha,int userId){return domain.buildDaemonBootstrapScript(staged,sha,userId);}
    public boolean hasSuBinaryHint(){return domain.hasSuBinaryHint();}
    public PairingInput parsePairing(String raw,String host,int port,String local){return domain.parsePairing(raw,host,port,local);}
}
