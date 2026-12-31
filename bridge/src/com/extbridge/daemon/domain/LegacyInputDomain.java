package com.extbridge.daemon.domain;

import com.extbridge.daemon.repo.LegacyInputCommands;
/** v1 command semantics. A wire acknowledgement is not proof of injection. */
public final class LegacyInputDomain {
    private final LegacyInputCommands repo;
    public LegacyInputDomain(LegacyInputCommands repo){this.repo=repo;}
    public void toggle(){repo.setModeAndSync(repo.getMode()==0?1:0);}
    public void setMode(int requested){repo.setModeAndSync(requested!=0?1:0);}
    public int mode(){return repo.getMode();}
    public void back(){repo.back();}
    public void home(){repo.home();}
    public void mouse(int action,float a1,float a2){repo.mouse(action,a1,a2);}
    public void keyOrText(int sub,int arg1,int arg2,String text){
        if(sub==0)repo.key(arg1,arg2);
        else if(sub==1)repo.ascii(text);
        else if(sub==2)repo.paste(arg1==1);
    }
    public void sideTouch(int action,float x,float y){repo.sideTouch(action,x,y);}
    public boolean capturedMouse(int action,float a1,float a2,float a3){return repo.capturedMouse(action,a1,a2,a3);}
    public boolean edgeHover(float px,float py){return repo.edgeHover(px,py);}
    public int cursorX(){return repo.cursorX();}
    public int cursorY(){return repo.cursorY();}
    public int lastInjectionStatus(){return repo.lastInjectionStatus();}
}
