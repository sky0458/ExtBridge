package com.extbridge.daemon.controller;
import android.os.Parcel;
public final class LegacyTaskWireController {
    private final LegacyTaskWireCodec codec;
    public LegacyTaskWireController(LegacyTaskWireCodec codec){this.codec=codec;}
    public boolean handles(int code){return LegacyTaskWireCodec.handles(code);}
    public boolean transact(int code,Parcel data,Parcel reply){
        return codec.transact(code,new LegacyTaskWireCodec.Reader(){
            public int readInt(){return data.readInt();}
            public String readString(){return data.readString();}
        },reply==null?null:new LegacyTaskWireCodec.Writer(){
            public void writeInt(int v){reply.writeInt(v);}
            public void writeString(String v){reply.writeString(v);}
        });
    }
}
