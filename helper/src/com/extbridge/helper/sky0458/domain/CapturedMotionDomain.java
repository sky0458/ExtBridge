package com.extbridge.helper.sky0458.domain;

import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.repo.CapturedInputRepository;
/** A capture generation owns the accumulated motion and its worker. */
public final class CapturedMotionDomain {
    private final CapturedInputRepository repo;
    public CapturedMotionDomain(CapturedInputRepository repo){this.repo=repo;}
    private long epoch=1,nextTicket=1,workerTicket;
    private float dx,dy;
    public synchronized long epoch(){return epoch;}
    public synchronized boolean current(long token){return token==epoch;}
    public synchronized void reset(){epoch++;workerTicket=0;dx=dy=0f;}
    public synchronized long offer(float x,float y){
        dx+=x;dy+=y;
        if(workerTicket!=0)return 0;
        workerTicket=nextTicket++;
        return workerTicket;
    }
    public synchronized CapturedDelta drain(long token){
        if(workerTicket!=token)return null;
        CapturedDelta value=new CapturedDelta(dx,dy);dx=dy=0f;
        if(Math.abs(value.x)<.01f&&Math.abs(value.y)<.01f){workerTicket=0;return null;}
        return value;
    }
    public synchronized void finish(long token){if(workerTicket==token)workerTicket=0;}
    public synchronized long exit(long ticket){
        if(workerTicket!=ticket)return 0;
        dx=dy=0f;workerTicket=0;
        return epoch;
    }
    public synchronized void reject(long token){if(workerTicket==token){dx=dy=0f;workerTicket=0;}}
    /** Check local epoch just before IPC. A v1 call already accepted remotely
     * cannot be revoked locally and still requires daemon/session acceptance. */
    private synchronized boolean ownsWorker(long ticket){return workerTicket==ticket;}
    public boolean sendMove(long token,CapturedDelta delta){
        CapturedDelta d=scale(delta,repo.settings());
        if(!ownsWorker(token))return false;
        int[] result=repo.send(0,d.x,d.y,0f);
        return result!=null&&result.length>0&&result[0]!=0;
    }
    public void send(long token,int action,float a1,float a2,float a3){
        if(current(token))repo.send(action,a1,a2,a3);
    }
    public static CapturedDelta scale(CapturedDelta d,CapturedMotionSettings settings){
        float res=1.0f;
        if(settings.width>0&&settings.height>0)res=Math.max(.85f,Math.min(2.2f,Math.min(settings.width,settings.height)/1440f));
        float mag=(float)Math.hypot(d.x,d.y);
        float accel=1.0f+Math.min(1.45f,mag*.045f);
        float gain=settings.userMultiplier*res*accel;
        return new CapturedDelta(d.x*gain,d.y*gain);
    }
}
