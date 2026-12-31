package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.DockAutoHideDomain;
import com.extbridge.helper.sky0458.model.DockAutoHideAction;
public final class DockAutoHideService{
    private DockAutoHideService(){}
    public static DockAutoHideAction decide(boolean autoHide,boolean ime,boolean launcher,boolean panel,boolean split,
            boolean bubble,boolean hovered,boolean pressed,boolean hidden,boolean scheduled,boolean force){
        return DockAutoHideAction.valueOf(DockAutoHideDomain.decide(autoHide,ime,launcher,panel,split,bubble,hovered,pressed,hidden,scheduled,force).name());
    }
}
