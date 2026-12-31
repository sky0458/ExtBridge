package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.model.RightClickDecision;
import com.extbridge.helper.sky0458.domain.RightClickDomain;
import java.util.function.BooleanSupplier;
public final class RightClickService{
    private final RightClickDomain domain=new RightClickDomain();
    public RightClickDecision classify(boolean p,boolean d,boolean dock,BooleanSupplier t,BooleanSupplier s,boolean launcher,BooleanSupplier hit){
        return domain.classify(p,d,dock,t,s,launcher,hit);
    }
}
