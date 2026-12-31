package com.extbridge.daemon.repo.manager;
import java.lang.reflect.Method;
import java.util.function.Supplier;
public final class AndroidInputFocusRepository{
    private final Supplier<Object> atm,window;private final Supplier<Method> focusMethod,moveMethod;
    public AndroidInputFocusRepository(Supplier<Object> atm,Supplier<Object> wm,Supplier<Method> focus,Supplier<Method> move){
        this.atm=atm;window=wm;focusMethod=focus;moveMethod=move;
    }
    public void focus(int dispId) {
        if (dispId <= 0) return;
        try {
            if (focusMethod.get() != null) {
                focusMethod.get().invoke(atm.get(), dispId);
            }
        } catch (Throwable ignored) {}
        try {
            if (moveMethod.get() != null) {
                moveMethod.get().invoke(window.get(), dispId, "ExtBridge");
            }
        } catch (Throwable ignored) {}
    }
    public void reassertDefault(){
        try{if(window.get()!=null&&moveMethod.get()!=null)moveMethod.get().invoke(window.get(),0,"extMirSideCap");}catch(Throwable ignored){}
    }
}
