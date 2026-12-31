package com.extbridge.daemon.controller;

import com.extbridge.daemon.service.LegacyInputService;
/** Verbatim legacy field shape and synchronous/oneway acknowledgement semantics. */
public final class LegacyInputWireCodec {
    public interface Reader { int readInt(); float readFloat(); String readString(); }
    public interface Writer { void writeInt(int value); }
    private final LegacyInputService service;
    public LegacyInputWireCodec(LegacyInputService service){this.service=service;}
    public static boolean handles(int code){
        return code==10||code==11||code==13||code==14||code==17||code==18||code==19||code==41||code==42||code==43;
    }
    public boolean transact(int code,Reader data,Writer reply){
        switch(code){
            case 10:
                service.toggle();
                if(reply!=null)reply.writeInt(service.mode());
                return true;
            case 11:
                service.back();
                return true;
            case 13:
                service.home();
                return true;
            case 14:
                if(reply!=null)reply.writeInt(service.mode());
                return true;
            case 17: {
                int actionType=data.readInt();
                float a1=data.readFloat(),a2=data.readFloat();
                service.mouse(actionType,a1,a2);
                if(reply!=null){
                    reply.writeInt(service.cursorX());
                    reply.writeInt(service.cursorY());
                    reply.writeInt(service.lastInjectionStatus());
                }
                return true;
            }
            case 18: {
                int sub=data.readInt(),arg1=data.readInt(),arg2=data.readInt();
                String txt=data.readString();
                service.keyOrText(sub,arg1,arg2,txt);
                if(reply!=null)reply.writeInt(1);
                return true;
            }
            case 19: {
                int mode=data.readInt();
                service.setMode(mode);
                if(reply!=null)reply.writeInt(service.mode());
                return true;
            }
            case 41: {
                int action=data.readInt();
                float sx=data.readFloat(),sy=data.readFloat();
                service.sideTouch(action,sx,sy);
                if(reply!=null)reply.writeInt(1);
                return true;
            }
            case 42: {
                int actionType=data.readInt();
                float a1=data.readFloat(),a2=data.readFloat(),a3=data.readFloat();
                boolean stay=service.capturedMouse(actionType,a1,a2,a3);
                if(reply!=null){
                    reply.writeInt(stay?1:0);
                    reply.writeInt(service.cursorX());
                    reply.writeInt(service.cursorY());
                }
                return true;
            }
            case 43: {
                float px=data.readFloat(),py=data.readFloat();
                boolean entered=service.edgeHover(px,py);
                if(reply!=null){
                    reply.writeInt(entered?1:0);
                    reply.writeInt(service.cursorX());
                    reply.writeInt(service.cursorY());
                }
                return true;
            }
            default:return false;
        }
    }
}
