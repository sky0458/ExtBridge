package com.extbridge.daemon.controller;
import android.hardware.HardwareBuffer;
import android.os.Parcel;
import com.extbridge.daemon.model.LegacySnapshotSink;
public final class LegacyGraphicsWireController {
    private final LegacyGraphicsWireCodec<HardwareBuffer> codec;
    public LegacyGraphicsWireController(LegacyGraphicsWireCodec<HardwareBuffer> codec){this.codec=codec;}
    public boolean handles(int code){return LegacyGraphicsWireCodec.handles(code);}
    public boolean transact(int code,Parcel data,Parcel reply){
        return codec.transact(code,new LegacyGraphicsWireCodec.Reader(){
            public int readInt(){return data.readInt();}
            public String readString(){return data.readString();}
        },reply==null?null:new LegacySnapshotSink<HardwareBuffer>(){
            public void writeInt(int v){reply.writeInt(v);}
            public void writeByteArray(byte[] v){reply.writeByteArray(v);}
            public void writeHardwareBuffer(HardwareBuffer b){b.writeToParcel(reply,0);}
        });
    }
}
