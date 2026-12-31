package com.extbridge.daemon.controller;
import android.os.*;
import java.util.function.IntPredicate;
/** Binder transport entry: trust before descriptor validation and any command route. */
public final class DaemonBinderEntry extends Binder {
    public static final String BINDER_DESC="com.extbridge.daemon.IBridgeControl";
    public interface Route{
        boolean handles(int code);
        boolean transact(int code,Parcel data,Parcel reply)throws RemoteException;
    }
    private final IntPredicate trusted;
    private final Route v2;
    private final Route[] legacy;
    public DaemonBinderEntry(IntPredicate trusted,Route v2,Route... legacy){this.trusted=trusted;this.v2=v2;this.legacy=legacy.clone();attachInterface(null,BINDER_DESC);}
    private boolean isTrustedCaller(int uid){return trusted.test(uid);}
    @Override protected boolean onTransact(int code,Parcel data,Parcel reply,int flags)throws RemoteException{
        if(code==IBinder.INTERFACE_TRANSACTION){if(reply!=null)reply.writeString(BINDER_DESC);return true;}
        if (!isTrustedCaller(Binder.getCallingUid())) {
            throw new SecurityException("Untrusted ExtBridge caller uid="+Binder.getCallingUid());
        }
        if (code >= 100 && code <= 102) {
            if(data==null||reply==null)return false;
            data.enforceInterface(BINDER_DESC);
            return v2.transact(code,data,reply);
        }
        if (code >= 10 && code <= 99) {
            if(data==null)return false;
            data.enforceInterface(BINDER_DESC);
        }
        for(Route route:legacy)if(route.handles(code))return route.transact(code,data,reply);
        return super.onTransact(code, data, reply, flags);
    }
}
