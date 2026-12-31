package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.WidgetPending;
/** Per-Activity pending widget allocation identity, cleared before processing each result. */
public final class WidgetPendingDomain{
    private WidgetPending pending;
    public void record(int slot,int id){pending=new WidgetPending(slot,id);}
    public boolean active(){return pending!=null&&pending.slot>=0;}
    public WidgetPending take(){WidgetPending current=pending;pending=null;return current;}
}
