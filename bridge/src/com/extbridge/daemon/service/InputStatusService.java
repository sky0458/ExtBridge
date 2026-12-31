package com.extbridge.daemon.service;
import com.extbridge.daemon.domain.InputStatusDomain;
public final class InputStatusService{
    private final InputStatusDomain d;
    public InputStatusService(InputStatusDomain d){this.d=d;}
    public int last(){return d.last();}public void record(int result){d.record(result);}
}
