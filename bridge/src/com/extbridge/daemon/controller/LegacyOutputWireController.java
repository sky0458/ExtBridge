package com.extbridge.daemon.controller;

import android.os.Parcel;
public final class LegacyOutputWireController {
    private final LegacyOutputWireCodec codec;
    public LegacyOutputWireController(LegacyOutputWireCodec codec){this.codec=codec;}
    public boolean handles(int code){return LegacyOutputWireCodec.handles(code);}
    public boolean transact(int code,Parcel data,Parcel reply){
        return codec.transact(code,new LegacyOutputWireCodec.Reader(){
            public int readInt(){return data.readInt();}
            public int dataAvail(){return data.dataAvail();}
        },reply==null?null:new LegacyOutputWireCodec.Writer(){
            public void writeInt(int value){reply.writeInt(value);}
            public void writeString(String value){reply.writeString(value);}
        });
    }
}
