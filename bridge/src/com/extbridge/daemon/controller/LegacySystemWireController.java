package com.extbridge.daemon.controller;
import android.os.Parcel;
public final class LegacySystemWireController {
    private final LegacySystemWireCodec codec;
    public LegacySystemWireController(LegacySystemWireCodec codec){this.codec=codec;}
    public boolean handles(int code){return LegacySystemWireCodec.handles(code);}
    public boolean transact(int code,Parcel data,Parcel reply){
        return codec.transact(code,new LegacySystemWireCodec.Reader(){
            public int readInt(){return data.readInt();}
            public String readString(){return data.readString();}
        },reply==null?null:new LegacySystemWireCodec.Writer(){
            public void writeInt(int value){reply.writeInt(value);}
            public void writeString(String value){reply.writeString(value);}
        });
    }
}
