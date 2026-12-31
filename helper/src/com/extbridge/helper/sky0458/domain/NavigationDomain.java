package com.extbridge.helper.sky0458.domain;
import java.util.function.IntConsumer;
/** Owns the currently connected AccessibilityService and state observer, not any display authority. */
public final class NavigationDomain<C>{
    private static final class Session<C>{
        final C context;final IntConsumer action;
        Session(C c,IntConsumer a){context=c;action=a;}
    }
    private volatile Session<C> running;
    private volatile Runnable observer;
    public C context(){Session<C> s=running;return s==null?null:s.context;}
    public boolean running(){return running!=null;}
    public void observe(Runnable r){observer=r;}
    public void connect(C context,IntConsumer action){running=new Session<>(context,action);notifyState();}
    public void disconnect(){running=null;notifyState();}
    private void notifyState(){Runnable r=observer;if(r!=null)r.run();}
    public void action(int code){Session<C> s=running;if(s!=null)s.action.accept(code);}
}
