package com.extbridge.helper.sky0458.repo;
import com.extbridge.helper.sky0458.model.*;
/** Android process/files/network/Binder boundary; domain owns pairing, fallback and handshake rules. */
public interface WirelessActivationRepository extends LocalAddressesRepository {
    boolean nativeAvailable();
    ActivationCommandResult startAdbServer(long timeout);
    ActivationCommandResult pair(String target,String code);
    ActivationCommandResult connect(String target,long timeout);
    String[] stageArtifact();
    String artifactSha();
    boolean stageValid(String path);
    String newRemoteStagePath();
    ActivationCommandResult pushArtifact(String target,String local,String remote);
    ActivationCommandResult pipeArtifact(String target,String local,String remote);
    ActivationCommandResult launchAdbDaemon(String target,String remote,boolean pushed,String expectedSha);
    void discardAdbStage(String target,String remote);
    void closeWifiAdb(String target);
    boolean autoCloseWifiAdb();
    DiscoveryEndpoints discovery();
    void stopPrivateAdb();
    void requestBinder();
    boolean binderConnected();
    void onConnected();
    String rootDiagnostic();
    String shizukuDiagnostic();
    long now();
    void sleep(long millis)throws InterruptedException;
}
