package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.repo.ControlCommandRepository;
import java.util.function.IntConsumer;
/** Commands from the authenticated legacy broadcast: no expanded authority. */
public final class ControlCommandDomain<B,C>{
    private final ControlCommandRepository<B,C> repo;
    public ControlCommandDomain(ControlCommandRepository<B,C> repo){this.repo=repo;}
    public boolean stopping(){return repo.stopping();}
    public void binderPush(C context,B cb){
        if(cb!=null&&repo.live(cb)){
            try{if(repo.descriptor(cb)){repo.bind(cb);repo.start(context);repo.refresh(context);}}catch(Throwable ignored){}
        }
    }
    public void refresh(C context){repo.refresh(context);}
    public void exit(C context){repo.exit(context);}
    public boolean dockEnabled(C context){return repo.dockEnabled(context);}
    public void dock(C context,boolean value){repo.dock(context,value);}
    public void toggleInput(C context,IntConsumer status){
        int mode=repo.toggleInput();if(mode>=0)status.accept(mode);repo.refresh(context);
    }
    public void rebuild(){repo.rebuild();}
    public void home(){repo.home();}
    public int mirror(C context,int side,java.util.function.IntSupplier requested){
        if(side>=0)repo.mirrorSide(side);
        int next=repo.mirror(requested.getAsInt());repo.refresh(context);return next;
    }
    public int mirrorSide(C context,int side){int next=repo.mirrorSide(side);repo.refresh(context);return next;}
    public void split(C context,int action,int arg,String pkg,String cls){repo.split(action,arg,pkg,cls);repo.refresh(context);}
    public void rotation(C context,int requested){
        int rot=requested;
        if(rot==90)rot=1;else if(rot==180)rot=2;else if(rot==270)rot=3;
        repo.rotate(rot>=0?rot:-1);repo.refresh(context);
    }
}
