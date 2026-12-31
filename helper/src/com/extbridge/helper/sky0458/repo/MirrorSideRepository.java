package com.extbridge.helper.sky0458.repo;
import com.extbridge.helper.sky0458.model.MirrorSideTheme;
public interface MirrorSideRepository<C>{
    MirrorSideTheme theme(C context);
    int sideMode();
    void setSideMode(int mode);
    void setMirrorMode(int mode);
    void refresh(C context);
    void touch(int action,float x,float y);
}
