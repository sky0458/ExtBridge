package com.extbridge.daemon.domain;
import java.util.*;
import com.extbridge.daemon.model.ExternalInputDevice;
import com.extbridge.daemon.repo.InputRoutingRepository;
/** Single owner of external input association lease, mode and observed inventory signature. */
public final class InputRoutingDomain{
    private final InputRoutingRepository repo;
    private final Object lock=new Object();
    private final InputAssociationLease lease=new InputAssociationLease();
    private volatile int mode=1,lastCount=-1;
    private volatile String lastSignature="";
    private volatile long lastMouseCheck;
    private volatile boolean cachedCursorPresent;
    public InputRoutingDomain(InputRoutingRepository repo){this.repo=repo;}
    public int mode(){return mode;}
    public int count(){return lastCount;}
    public void setModeAndSync(int next){mode=next;sync();}
    public void unbind(){
        synchronized(lock){
            try{if(repo.available()&&repo.removeAvailable())lease.clear(repo::unbind);}catch(Throwable ignored){}
        }
    }
    public void sync(){
        synchronized(lock){
            try{
                unbind();
                if(!repo.validTarget()||repo.uniqueId()==null||!repo.available())return;
                int[] observed={0};ArrayList<String> descs=new ArrayList<>();
                repo.visitDevices(d->{
                    observed[0]++;String desc=d.descriptor;
                    if(desc!=null)descs.add(desc);
                    if(mode!=0&&repo.addAvailable()&&desc!=null)lease.bind(desc,descriptor->repo.bind(descriptor,repo.uniqueId()));
                });int count=observed[0];
                Collections.sort(descs);lastSignature=String.join("|",descs);lastCount=count;
                if(repo.mirrorMode()==0&&repo.desktopId()>0&&mode!=0){
                    repo.localImePolicy(repo.desktopId());
                    if(count>0){
                        final int target=repo.desktopId();
                        if(repo.schedulerAvailable()){
                            repo.post(()->{if(repo.mirrorMode()==0&&repo.desktopId()==target&&mode!=0)repo.focus(target);});
                        }else repo.focus(target);
                    }
                }
                System.out.println("EXTBRIDGE_INPUT_MODE="+mode+" count="+count);repo.notifyHelper();
            }catch(Throwable t){t.printStackTrace();}
        }
    }
    public void check(){
        try{
            if(mode==0||!repo.available())return;
            int[] count={0};ArrayList<String> descriptors=new ArrayList<>();
            repo.visitDevices(d->{count[0]++;if(d.descriptor!=null)descriptors.add(d.descriptor);});
            Collections.sort(descriptors);
            if(count[0]!=lastCount||!String.join("|",descriptors).equals(lastSignature))sync();
        }catch(Throwable ignored){}
    }
    public boolean cursorPresent(){
        long now=repo.uptime();
        if(now-lastMouseCheck<4000L)return cachedCursorPresent;
        lastMouseCheck=now;boolean found=false;
        try{if(repo.available())found=repo.cursorDevicePresent();}catch(Throwable ignored){}
        cachedCursorPresent=found;return found;
    }
}
