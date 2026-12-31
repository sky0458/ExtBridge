package com.extbridge.daemon.domain;
import com.extbridge.daemon.repo.HelperIdentityRepository;
import java.security.MessageDigest;
import java.util.Locale;
/** Existing UID/certificate verification + five-second same-UID cache. */
public final class HelperIdentityDomain {
    private final HelperIdentityRepository repo;
    private final String expected;
    private volatile int verified=-1;
    private volatile long lastVerified;
    public HelperIdentityDomain(HelperIdentityRepository repo,String expected){this.repo=repo;this.expected=expected;}
    public int verifiedUid(){
        if(!repo.available())return -1;
        try{
            int uid=repo.currentUid();
            if(uid<=0){verified=-1;return -1;}
            long now=repo.uptimeMillis();
            if(uid==verified&&(now-lastVerified)<5000L)return uid;
            byte[] signer=repo.soleSigner();
            if(signer==null){verified=-1;return -1;}
            byte[] digest=MessageDigest.getInstance("SHA-256").digest(signer);
            StringBuilder hex=new StringBuilder(64);
            for(byte b:digest)hex.append(String.format(Locale.US,"%02x",b&0xff));
            if(!expected.equalsIgnoreCase(hex.toString())){
                System.err.println("EXTBRIDGE_SECURITY_REJECT untrusted com.extbridge.helper.sky0458 cert=");
                verified=-1;return -1;
            }
            verified=uid;lastVerified=now;return uid;
        }catch(Throwable ignored){verified=-1;return -1;}
    }
}
