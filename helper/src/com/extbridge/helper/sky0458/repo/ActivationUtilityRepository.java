package com.extbridge.helper.sky0458.repo;
/** Existing activation platform utility operations, no Android types in the contract. */
public interface ActivationUtilityRepository<C> {
    boolean nativeAdbAvailable(C context);
    void stopPrivateAdb(C context);
    String buildPcAdbCommand();
    String buildDaemonBootstrapScript(String staged,String sha,int userId);
    boolean hasSuBinaryHint();
}
