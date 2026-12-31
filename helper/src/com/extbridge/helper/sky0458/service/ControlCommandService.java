package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.ControlCommandDomain;
import java.util.function.IntConsumer;
public final class ControlCommandService<B,C>{
    private final ControlCommandDomain<B,C> domain;
    public ControlCommandService(ControlCommandDomain<B,C> domain){this.domain=domain;}
    public boolean stopping(){return domain.stopping();}
    public void binderPush(C c,B b){domain.binderPush(c,b);}
    public void refresh(C c){domain.refresh(c);}
    public void exit(C c){domain.exit(c);}
    public boolean dockEnabled(C c){return domain.dockEnabled(c);}
    public void dock(C c,boolean v){domain.dock(c,v);}
    public void toggleInput(C c,IntConsumer status){domain.toggleInput(c,status);}
    public void rebuild(){domain.rebuild();}
    public void home(){domain.home();}
    public int mirror(C c,int side,java.util.function.IntSupplier requested){return domain.mirror(c,side,requested);}
    public int mirrorSide(C c,int m){return domain.mirrorSide(c,m);}
    public void split(C c,int a,int arg,String p,String cls){domain.split(c,a,arg,p,cls);}
    public void rotation(C c,int n){domain.rotation(c,n);}
}
