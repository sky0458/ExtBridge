package com.extbridge.daemon.service;

import com.extbridge.daemon.domain.LegacyInputDomain;
public final class LegacyInputService {
    private final LegacyInputDomain domain;
    public LegacyInputService(LegacyInputDomain domain){this.domain=domain;}
    public void toggle(){domain.toggle();}
    public void setMode(int requested){domain.setMode(requested);}
    public int mode(){return domain.mode();}
    public void back(){domain.back();}
    public void home(){domain.home();}
    public void mouse(int action,float a1,float a2){domain.mouse(action,a1,a2);}
    public void keyOrText(int sub,int arg1,int arg2,String text){domain.keyOrText(sub,arg1,arg2,text);}
    public void sideTouch(int action,float x,float y){domain.sideTouch(action,x,y);}
    public boolean capturedMouse(int action,float a1,float a2,float a3){return domain.capturedMouse(action,a1,a2,a3);}
    public boolean edgeHover(float px,float py){return domain.edgeHover(px,py);}
    public int cursorX(){return domain.cursorX();}
    public int cursorY(){return domain.cursorY();}
    public int lastInjectionStatus(){return domain.lastInjectionStatus();}
}
