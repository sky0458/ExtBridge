package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.LauncherHostState;
public final class LauncherHostDomain<H>{
    private volatile LauncherHostState<H> state=new LauncherHostState<>(null,-1);
    public LauncherHostState<H> state(){return state;}
    public synchronized void set(H host,int id){state=new LauncherHostState<>(host,id);}
    public synchronized boolean clear(H host){if(state.host!=host)return false;state=new LauncherHostState<>(null,-1);return true;}
}
