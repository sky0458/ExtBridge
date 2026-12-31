package com.extbridge.daemon.controller;

import android.os.Parcel;
/** BridgeBinder authenticates and enforces descriptor before dispatch here. */
public final class LegacyInputWireController {
    private final LegacyInputWireCodec codec;
    public LegacyInputWireController(LegacyInputWireCodec codec){this.codec=codec;}
    public boolean handles(int code){return LegacyInputWireCodec.handles(code);}
    public boolean transact(int code,Parcel data,Parcel reply){
        return codec.transact(code,new LegacyInputWireCodec.Reader(){
            public int readInt(){return data.readInt();}
            public float readFloat(){return data.readFloat();}
            public String readString(){return data.readString();}
        },reply==null?null:reply::writeInt);
    }
}
