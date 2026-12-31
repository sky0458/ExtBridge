package com.extbridge.daemon.controller;
import com.extbridge.daemon.model.*;
import com.extbridge.daemon.service.LegacySystemCommandService;
public final class LegacySystemWireCodec {
    public interface Reader{int readInt();String readString();}
    public interface Writer{void writeInt(int value);void writeString(String value);}
    private final LegacySystemCommandService service;
    public LegacySystemWireCodec(LegacySystemCommandService service){this.service=service;}
    public static boolean handles(int code){return code==26||code==27||code==39||code==40;}
    public boolean transact(int code,Reader data,Writer reply){
        switch(code){
            case 26:
                if(reply!=null){
                    LegacySystemStatus st=service.status();
                    reply.writeInt(st.wifi);
                    reply.writeString(st.ssid);
                    reply.writeInt(st.bluetooth);
                    reply.writeString(st.bluetoothName);
                    reply.writeInt(st.airplane);
                    reply.writeInt(st.powerSave);
                    reply.writeInt(st.screenDimmed);
                }
                return true;
            case 27: {
                int act=data.readInt(),arg=data.readInt();
                String str=data.readString();
                boolean ok=service.action(act,arg,str);
                if(reply!=null)reply.writeInt(ok?1:0);
                return true;
            }
            case 39:
                if(reply!=null){
                    LegacyTelemetryStatus st=service.telemetry();
                    reply.writeString(st.audioRoute);
                    reply.writeString(st.audioDetail);
                    reply.writeString(st.mediaPkg);
                    reply.writeInt(st.mediaState);
                    reply.writeString(st.mediaTitle);
                    reply.writeString(st.mediaSubtitle);
                    reply.writeString(st.calendar);
                    reply.writeString(st.battery);
                    reply.writeString(st.wifi);
                }
                return true;
            case 40:
                boolean ok=service.grantWidgetBind();
                if(reply!=null)reply.writeInt(ok?1:0);
                return true;
            default:return false;
        }
    }
}
