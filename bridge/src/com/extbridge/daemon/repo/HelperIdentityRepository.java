package com.extbridge.daemon.repo;
/** The package manager must provide the current UID and the sole APK signer. */
public interface HelperIdentityRepository {
    boolean available();
    int currentUid() throws Exception;
    long uptimeMillis();
    byte[] soleSigner() throws Exception;
}
