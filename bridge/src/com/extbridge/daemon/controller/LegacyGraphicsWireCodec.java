package com.extbridge.daemon.controller;
import com.extbridge.daemon.model.LegacySnapshotSink;
import com.extbridge.daemon.service.LegacyGraphicsCommandService;
public final class LegacyGraphicsWireCodec<Buffer> {
    public interface Reader{int readInt();String readString();}
    private final LegacyGraphicsCommandService<Buffer> service;
    public LegacyGraphicsWireCodec(LegacyGraphicsCommandService<Buffer> service){this.service=service;}
    public static boolean handles(int code){return code==22||code==44;}
    public boolean transact(int code,Reader data,LegacySnapshotSink<Buffer> reply){
        switch(code){
            case 22:
                boolean force=data.readInt()==1;
                byte[] wp=service.wallpaper(force);
                if(reply!=null)reply.writeByteArray(wp);
                return true;
            case 44: {
                int reqTid=data.readInt();
                String pkg=data.readString();
                int modeFlag=data.readInt();
                if(reply!=null)service.snapshot(reqTid,pkg,modeFlag,reply);
                return true;
            }
            default:return false;
        }
    }
}
