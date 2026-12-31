package com.extbridge.helper.sky0458.repo;
import com.extbridge.helper.sky0458.model.*;
public interface PrivilegedActivationRepository extends WirelessActivationRepository {
    boolean shizukuAlive();
    boolean shizukuPreV11();
    boolean shizukuGranted();
    ArtifactBytes readArtifactBytes();
    ActivationCommandResult rootLaunch(String localStage,String expectedSha);
    ActivationCommandResult shizukuStage(String remote,byte[] jar);
    ActivationCommandResult shizukuLaunch(String remote,String expectedSha,boolean staged);
    void discardShizukuStage(String remote);
    void enableAutoRoot();
    void enableAutoShizuku();
}
