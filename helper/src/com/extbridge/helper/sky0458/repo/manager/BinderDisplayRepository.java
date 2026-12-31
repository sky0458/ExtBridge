package com.extbridge.helper.sky0458.repo.manager;

import android.os.IBinder;
import android.os.Parcel;
import com.extbridge.common.protocol.DisplayProtocol;
import com.extbridge.helper.sky0458.repo.DisplayControlRepository;
import com.extbridge.helper.sky0458.model.DisplayChoices.*;
import java.util.*;
import java.util.function.Supplier;

public final class BinderDisplayRepository implements DisplayControlRepository {
    private final Supplier<IBinder> binder;
    private final String descriptor;
    public BinderDisplayRepository(Supplier<IBinder> binder, String descriptor) {
        this.binder=binder;this.descriptor=descriptor;
    }
    @Override public Snapshot snapshot() {
        IBinder b = binder.get();
        if (b == null) return Snapshot.unavailable(Snapshot.Transport.OFFLINE);
        Parcel data = Parcel.obtain(), reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(descriptor);
            if (!b.transact(DisplayProtocol.CATALOG, data, reply, 0)
                    || reply.dataAvail() < 24 || reply.readInt() != DisplayProtocol.VERSION)
                return Snapshot.unavailable(Snapshot.Transport.UNSUPPORTED);
            long epoch = reply.readLong();
            int active = reply.readInt();
            boolean suspended = reply.readInt() == 1;
            int count = reply.readInt();
            if (count < 0 || count > DisplayProtocol.MAX_DISPLAYS || reply.dataAvail() < 4 * count + 4)
                return Snapshot.unavailable(Snapshot.Transport.UNSUPPORTED);
            Set<Integer> owned = new HashSet<>();
            for (int i=0;i<count;i++) owned.add(reply.readInt());
            int n = reply.readInt();
            if (n < 0 || n > DisplayProtocol.MAX_DISPLAYS || reply.dataAvail() != n * 20)
                return Snapshot.unavailable(Snapshot.Transport.UNSUPPORTED);
            List<RemoteDisplay> list = new ArrayList<>();
            for(int i=0;i<n;i++) list.add(new RemoteDisplay(reply.readInt(),reply.readLong(),
                    reply.readInt()==1,reply.readInt()==1));
            return new Snapshot(Snapshot.Transport.READY,epoch,active,suspended,owned,list);
        } catch (Exception rejected) { return Snapshot.unavailable(Snapshot.Transport.UNSUPPORTED); }
        finally { data.recycle(); reply.recycle(); }
    }
    private boolean action(int code, long epoch, int id, long generation) {
        IBinder b = binder.get();
        if (b == null) return false;
        Parcel data=Parcel.obtain(), reply=Parcel.obtain();
        try {
            data.writeInterfaceToken(descriptor);
            data.writeLong(epoch);
            if(code==DisplayProtocol.SELECT_LEGACY) { data.writeInt(id);data.writeLong(generation); }
            return b.transact(code,data,reply,0) && reply.dataAvail()==4 && reply.readInt()==1;
        } catch(Exception rejected) {return false;}
        finally {data.recycle();reply.recycle();}
    }
    @Override public boolean selectLegacy(long epoch,int id,long generation) {
        return action(DisplayProtocol.SELECT_LEGACY,epoch,id,generation);
    }
    @Override public boolean suspendLegacy(long epoch) {
        return action(DisplayProtocol.SUSPEND_LEGACY,epoch,-1,0);
    }
}
