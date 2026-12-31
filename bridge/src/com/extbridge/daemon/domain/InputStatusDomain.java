package com.extbridge.daemon.domain;
public final class InputStatusDomain{
    private volatile int result=1;
    public void record(int result){this.result=result;}
    public int last(){return result;}
}
