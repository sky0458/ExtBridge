package com.extbridge.daemon.service;
import com.extbridge.daemon.domain.BrightnessDomain;
import com.extbridge.daemon.model.BrightnessRecord;
public final class BrightnessService {
    private final BrightnessDomain domain;
    public BrightnessService(BrightnessDomain domain){this.domain=domain;}
    public boolean exists(){return domain.exists();}
    public boolean write(BrightnessRecord value){return domain.save(value);}
    public BrightnessRecord read(){return domain.read();}
    public boolean clearAfterVisible(int value){return domain.clearAfterVisible(value);}
}
