package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.PairingInput;
import com.extbridge.helper.sky0458.repo.ActivationUtilityRepository;
public final class ActivationUtilityDomain<C> {
    private final ActivationUtilityRepository<C> repo;
    public ActivationUtilityDomain(ActivationUtilityRepository<C> repo){this.repo=repo;}
    public boolean nativeAdbAvailable(C context){return repo.nativeAdbAvailable(context);}
    public void stopPrivateAdb(C context){repo.stopPrivateAdb(context);}
    public String buildPcAdbCommand(){return repo.buildPcAdbCommand();}
    public String buildDaemonBootstrapScript(String staged,String sha,int userId){return repo.buildDaemonBootstrapScript(staged,sha,userId);}
    public boolean hasSuBinaryHint(){return repo.hasSuBinaryHint();}
    public PairingInput parsePairing(String raw,String host,int port,String local){return PairingInputDomain.parse(raw,host,port,local);}
}
