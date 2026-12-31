package com.extbridge.helper.sky0458.domain;
/** Per-Activity pending delta and held-button state; no Android or executor. */
public final class TouchpadQueueDomain{
    private float x,y;
    private boolean inFlight;
    private volatile boolean held;
    public void command(int type){if(type==3)held=true;else if(type==4||type==1)held=false;}
    public synchronized boolean offer(float dx,float dy){x+=dx;y+=dy;if(inFlight)return false;inFlight=true;return true;}
    public synchronized float[] drain(){
        float dx=x,dy=y;x=y=0f;
        if(Math.abs(dx)<.01f&&Math.abs(dy)<.01f){inFlight=false;return null;}
        return new float[]{dx,dy};
    }
    public synchronized void finish(){inFlight=false;}
    public synchronized void rejected(){x=y=0f;inFlight=false;}
    public synchronized boolean releaseHeld(boolean locked){
        boolean was=held||locked;held=false;
        if(was)x=y=0f;
        return was;
    }
}
