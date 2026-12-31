package com.extbridge.common.domain;

import java.util.function.IntSupplier;
/** Preserve each original trust boundary; unknown broadcast identities rely on
 * the existing signature-protected manifest, never authorize direct Binder. */
public final class PeerTrustDomain {
    private PeerTrustDomain(){}
    public static boolean systemOrShell(int uid){return uid==0||uid==1000||uid==2000;}
    public static boolean daemonCaller(int uid,int self,IntSupplier verifiedHelper){
        if(uid<0)return false;
        if(uid==self||systemOrShell(uid))return true;
        int verified=verifiedHelper.getAsInt();
        return verified>0&&uid==verified;
    }
    public static boolean providerCaller(int uid,int self){return systemOrShell(uid)||uid==self;}
    public static boolean protectedBroadcast(boolean internal,boolean identityAvailable,int uid,int invalid,int self){
        return internal||!identityAvailable||uid==invalid||providerCaller(uid,self);
    }
    public static boolean daemonBinderPush(boolean internal,boolean stopping,boolean identityAvailable,int uid,int invalid){
        return !internal&&!stopping&&(!identityAvailable||uid==invalid||systemOrShell(uid));
    }
}
