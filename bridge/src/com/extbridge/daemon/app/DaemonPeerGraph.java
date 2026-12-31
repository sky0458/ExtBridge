package com.extbridge.daemon.app;
import android.content.Context;
import android.os.IBinder;
import java.util.concurrent.Executor;
import java.util.function.*;
import com.extbridge.daemon.repo.manager.AndroidHelperTransport;
import com.extbridge.daemon.repo.manager.AndroidDaemonPeerChannel;
import com.extbridge.daemon.domain.PeerDeliveryDomain;
public final class DaemonPeerGraph {
    private DaemonPeerGraph(){}
    public static AndroidDaemonPeerChannel create(AndroidHelperTransport t,Supplier<Context> ctx,Supplier<IBinder> cb,BooleanSupplier shutdown,IntSupplier uid,
            IntPredicate trusted,Runnable death,Executor push,Executor io){
        PeerDeliveryDomain domain=new PeerDeliveryDomain();
        return new AndroidDaemonPeerChannel(t,ctx,cb,shutdown,uid,trusted,death,push,io,domain::admitPush,domain::admitNeed,domain::lastAttempt);
    }
}
