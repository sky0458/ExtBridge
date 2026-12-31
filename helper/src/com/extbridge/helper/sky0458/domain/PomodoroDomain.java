package com.extbridge.helper.sky0458.domain;
/** Original sidebar 25-minute elapsed-realtime countdown, independent of view attach/rebuild. */
public final class PomodoroDomain{
    private boolean running;
    private long remain=25*60,lastTick;
    public boolean running(){return running;}
    public long remain(){return remain;}
    public void toggle(long now){running=!running;lastTick=now;}
    public void reset(long now){running=false;remain=25*60;lastTick=now;}
    public boolean tick(long now){
        if(!running)return false;
        if(lastTick>0){
            long delta=(now-lastTick)/1000L;
            if(delta>0){remain=Math.max(0L,remain-delta);lastTick+=delta*1000L;
                if(remain==0L){running=false;return true;}
            }
        }else lastTick=now;
        return false;
    }
}
