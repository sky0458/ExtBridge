package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.PomodoroDomain;
public final class PomodoroService{
    private final PomodoroDomain d=new PomodoroDomain();
    public boolean running(){return d.running();}
    public long remain(){return d.remain();}
    public void toggle(long now){d.toggle(now);}
    public void reset(long now){d.reset(now);}
    public boolean tick(long now){return d.tick(now);}
}
