package com.extbridge.daemon.controller;
import com.extbridge.daemon.model.*;
import com.extbridge.daemon.service.LegacyTaskCommandService;
import java.util.List;
public final class LegacyTaskWireCodec {
    public interface Reader {int readInt();String readString();}
    public interface Writer {void writeInt(int value);void writeString(String value);}
    private final LegacyTaskCommandService service;
    public LegacyTaskWireCodec(LegacyTaskCommandService service){this.service=service;}
    public static boolean handles(int code){return code==12||code==20||code==23||code==24||code==25||(code>=30&&code<=33)||(code>=35&&code<=37);}
    public boolean transact(int code,Reader data,Writer reply){
        switch(code){
            case 12:
                service.relaunch();
                return true;
            case 20: {
                String pkg=data.readString(),cls=data.readString();
                boolean ok=service.launchComponent(pkg,cls);
                if(reply!=null)reply.writeInt(ok?1:0);
                return true;
            }
            case 23:
                if(reply!=null){
                    List<TaskFacts.Row> rows=service.tasks();
                    reply.writeInt(rows.size());
                    for(TaskFacts.Row row:rows){
                        reply.writeInt(row.taskId);reply.writeString(row.pkg);reply.writeInt(row.flags);
                    }
                }
                return true;
            case 24: {
                int tid=data.readInt();
                String pkg=data.readString();
                boolean ok=service.switchToTask(tid,pkg);
                if(reply!=null)reply.writeInt(ok?1:0);
                return true;
            }
            case 25: {
                int tid=data.readInt();
                boolean ok=service.removeTask(tid);
                if(reply!=null)reply.writeInt(ok?1:0);
                return true;
            }
            case 30: {
                String pkg=data.readString();
                int mode=service.prepareApp(pkg);
                if(reply!=null)reply.writeInt(mode);
                return true;
            }
            case 31: {
                String modes=service.appModes();
                if(reply!=null)reply.writeString(modes);
                return true;
            }
            case 32: {
                String pkg=data.readString();
                int mode=data.readInt(),restart=data.readInt();
                boolean applied=service.setAppMode(pkg,mode,restart);
                if(reply!=null)reply.writeInt(applied?1:0);
                return true;
            }
            case 33:
                service.resetAppModes();
                if(reply!=null)reply.writeInt(1);
                return true;
            case 35: {
                int action=data.readInt(),arg=data.readInt();
                String pkg=data.readString(),cls=data.readString();
                boolean ok=service.splitAction(action,arg,pkg,cls);
                if(reply!=null){
                    LegacySplitStatus st=service.splitStatus();
                    reply.writeInt(ok?1:0);
                    reply.writeInt(st.active);
                    reply.writeInt(st.ratioPct);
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
            }
            case 36: {
                int tid=data.readInt();
                String pkg=data.readString();
                int enableFreeform=data.readInt();
                int result=service.setTaskWindowMode(tid,pkg,enableFreeform);
                if(reply!=null)reply.writeInt(result);
                return true;
            }
            case 37: {
                int tid=data.readInt();
                String pkg=data.readString();
                boolean ok=service.minimize(tid,pkg);
                if(reply!=null)reply.writeInt(ok?1:0);
                return true;
            }
            default:return false;
        }
    }
}
