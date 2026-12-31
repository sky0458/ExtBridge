package com.extbridge.daemon.controller;
import android.os.Parcel;
import com.extbridge.common.model.Screen;
import com.extbridge.common.protocol.DisplayProtocol;
import com.extbridge.daemon.model.RemoteCatalog;
import com.extbridge.daemon.service.DisplayControlService;

/** Only reached after existing descriptor/UID gate; caller serializes with the legacy resource lock. */
public final class DisplayWireController {
    private final DisplayControlService service;
    public DisplayWireController(DisplayControlService service){this.service=service;}
    public boolean transact(int code, Parcel data, Parcel reply){
        if(data==null||reply==null)return false;
        if(code==DisplayProtocol.CATALOG){
            if(data.dataAvail()!=0)return false;
            RemoteCatalog value=service.snapshot();
            int[] ids=value.owned();
            if(ids.length>DisplayProtocol.MAX_DISPLAYS)return false;
            reply.writeInt(DisplayProtocol.VERSION);reply.writeLong(value.epoch);
            reply.writeInt(value.active);reply.writeInt(value.suspended?1:0);
            reply.writeIntArray(ids);
            int n=Math.min(value.screens.size(),DisplayProtocol.MAX_DISPLAYS);
            reply.writeInt(n);
            for(int i=0;i<n;i++){
                Screen item=value.screens.get(i);
                reply.writeInt(item.id);reply.writeLong(item.generation);
                reply.writeInt(item.legacyEligible()?1:0);reply.writeInt(item.presentation?1:0);
            }
            return true;
        }
        if(code==DisplayProtocol.SELECT_LEGACY){
            if(data.dataAvail()!=20)return false;
            reply.writeInt(service.select(data.readLong(),data.readInt(),data.readLong())?1:0);
            return true;
        }
        if(code==DisplayProtocol.SUSPEND_LEGACY){
            if(data.dataAvail()!=8)return false;
            reply.writeInt(service.suspend(data.readLong())?1:0);
            return true;
        }
        return false;
    }
}
