package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.WidgetPendingDomain;
import com.extbridge.helper.sky0458.model.WidgetPending;
public final class WidgetPendingService{
    private final WidgetPendingDomain d=new WidgetPendingDomain();
    public void record(int slot,int id){d.record(slot,id);}
    public boolean active(){return d.active();}
    public WidgetPending take(){return d.take();}
}
