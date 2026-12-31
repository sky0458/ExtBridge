package com.extbridge.helper.sky0458.repo.manager;
import android.os.IBinder;
import android.os.Parcel;
import com.extbridge.helper.sky0458.model.LegacyStatusRecord;
/** The actual v1 status Binder transaction. Mandatory truncation never marks connected. */
public final class LegacyStatusRepository {
    private LegacyStatusRepository(){}
    public static <T extends LegacyStatusRecord> T read(T value){
        IBinder b=BinderConnectionRepository.getService();
        if(b==null)return value;
        Parcel data=BinderConnectionRepository.obtainInterfaceParcel(),reply=Parcel.obtain();
        try{
            if(b.transact(15,data,reply,0)){
                LegacyStatusCodec.decode(value,new LegacyStatusCodec.Reader(){
                    public int readInt(){return reply.readInt();}
                    public String readString(){return reply.readString();}
                    public int dataAvail(){return reply.dataAvail();}
                });
                if(BinderConnectionRepository.getService()!=b)value.connected=false;
            }
        }catch(Throwable rejected){value.connected=false;}
        finally{data.recycle();reply.recycle();}
        return value;
    }
}
