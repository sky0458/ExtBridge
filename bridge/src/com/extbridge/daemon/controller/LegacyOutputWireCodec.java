package com.extbridge.daemon.controller;

import com.extbridge.daemon.model.LegacyOutputStatus;
import com.extbridge.daemon.service.LegacyOutputCommandService;

/** v1 output request/response shapes, including optional rotation and shutdown ack. */
public final class LegacyOutputWireCodec {
    public interface Reader { int readInt(); int dataAvail(); }
    public interface Writer { void writeInt(int value); void writeString(String value); }
    private final LegacyOutputCommandService service;
    public LegacyOutputWireCodec(LegacyOutputCommandService service){this.service=service;}
    public static boolean handles(int code){
        return code==15||code==16||code==21||code==28||code==29||code==34||code==38||code==99;
    }
    public boolean transact(int code,Reader data,Writer reply){
        switch(code){
            case 15:
                if(reply!=null){
                    LegacyOutputStatus st=service.status();
                    reply.writeInt(st.extId);
                    reply.writeInt(st.vdId);
                    reply.writeInt(st.physW);
                    reply.writeInt(st.physH);
                    reply.writeInt(st.physFpsX100);
                    reply.writeInt(st.virtW);
                    reply.writeInt(st.virtH);
                    reply.writeInt(st.virtDpi);
                    reply.writeInt(st.virtFpsX100);
                    reply.writeInt(st.inputMode);
                    reply.writeInt(st.cursorX);
                    reply.writeInt(st.cursorY);
                    reply.writeInt(st.lastInputCount);
                    reply.writeString(st.modesSummary);
                    reply.writeString(st.renderMode);
                    reply.writeInt(st.mirrorMode);
                    reply.writeInt(st.fullscreenPolicy);
                    reply.writeInt(st.rotation);
                    reply.writeInt(st.lastInjectStatus);
                    reply.writeInt(st.splitActive);
                    reply.writeInt(st.splitRatioPct);
                    reply.writeString(st.slot0);
                    reply.writeString(st.slot1);
                    reply.writeInt(st.sideMode);
                    reply.writeInt(st.sideId);
                    reply.writeInt(st.d0W);
                    reply.writeInt(st.d0H);
                    reply.writeInt(st.mirX);
                    reply.writeInt(st.mirY);
                    reply.writeInt(st.mirW);
                    reply.writeInt(st.mirH);
                }
                return true;
            case 16: {
                int w=data.readInt(),h=data.readInt(),dpi=data.readInt(),fpsX100=data.readInt(),physModeId=data.readInt();
                int reqRot=data.dataAvail()>0?data.readInt():-1;
                boolean ok=service.applyConfig(w,h,dpi,fpsX100,physModeId,reqRot);
                if(reply!=null){
                    reply.writeInt(ok?1:0);
                    reply.writeInt(service.lastPhysicalResult());
                    reply.writeInt(service.physicalWidth());
                    reply.writeInt(service.physicalHeight());
                    reply.writeInt(service.physicalFpsX100());
                }
                return true;
            }
            case 21:
                service.rebuild();
                if(reply!=null)reply.writeInt(1);
                return true;
            case 28: {
                int req=data.readInt();
                service.setMirrorMode(req);
                if(reply!=null)reply.writeInt(service.mirrorMode());
                return true;
            }
            case 29: {
                int req=data.readInt();
                service.setFullscreenPolicy(req);
                if(reply!=null)reply.writeInt(service.fullscreenPolicy());
                return true;
            }
            case 34: {
                int reqRot=data.readInt();
                int cur=service.setRotation(reqRot);
                if(reply!=null)reply.writeInt(cur);
                return true;
            }
            case 38: {
                int req=data.readInt();
                service.setSideMode(req);
                if(reply!=null)reply.writeInt(service.sideMode());
                return true;
            }
            case 99:
                service.beginShutdown();
                if(reply!=null)reply.writeInt(1);
                service.scheduleExit();
                return true;
            default:return false;
        }
    }
}
