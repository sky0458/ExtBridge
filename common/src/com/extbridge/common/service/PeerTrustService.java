package com.extbridge.common.service;
import com.extbridge.common.domain.PeerTrustDomain;
import java.util.function.IntSupplier;
public final class PeerTrustService {
    private PeerTrustService(){}
    public static boolean systemOrShell(int uid){return PeerTrustDomain.systemOrShell(uid);}
    public static boolean daemonCaller(int uid,int self,IntSupplier verifiedHelper){return PeerTrustDomain.daemonCaller(uid,self,verifiedHelper);}
    public static boolean providerCaller(int uid,int self){return PeerTrustDomain.providerCaller(uid,self);}
    public static boolean protectedBroadcast(boolean internal,boolean known,int uid,int invalid,int self){return PeerTrustDomain.protectedBroadcast(internal,known,uid,invalid,self);}
    public static boolean daemonBinderPush(boolean internal,boolean stopping,boolean known,int uid,int invalid){return PeerTrustDomain.daemonBinderPush(internal,stopping,known,uid,invalid);}
}
