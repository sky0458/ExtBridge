package com.extbridge.daemon.domain;
import com.extbridge.daemon.model.InjectionOutcome;
import com.extbridge.daemon.repo.KeyboardRuntimeRepository;
/** Original key/ASCII selected target and explicit Back compatibility; non-default unstampable target rejects. */
public final class KeyboardDomain{
    private static final int BACK=4;
    private final KeyboardRuntimeRepository repo;
    public KeyboardDomain(KeyboardRuntimeRepository repo){this.repo=repo;}
    private int target(){return repo.mirrorMode()==1?0:repo.desktopId();}
    public void key(int code,int meta){
        if(!repo.validExternal())return;
        try{
            int id=target();if(id<0||!repo.injectionAvailable())return;
            if(id==0&&code==BACK&&meta==0&&repo.helperTopDefault())return;
            if(id>0)repo.focus(id);
            InjectionOutcome outcome=repo.keyPair(id,code,meta);
            if(!outcome.accepted&&outcome.stamped&&code==BACK&&meta==0)repo.backFallback(id);
        }catch(Throwable t){t.printStackTrace();}
    }
    public void ascii(String text){
        if(!repo.validExternal())return;
        try{int id=target();if(id<0||!repo.injectionAvailable()||text==null||text.isEmpty())return;repo.ascii(id,text);}catch(Throwable t){t.printStackTrace();}
    }
}
