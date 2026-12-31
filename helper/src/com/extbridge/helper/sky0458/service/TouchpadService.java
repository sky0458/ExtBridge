package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.TouchpadDomain;
import com.extbridge.helper.sky0458.model.LegacyStatusRecord;
import com.extbridge.helper.sky0458.model.TouchpadTextKind;
import java.util.concurrent.ExecutorService;
import java.util.function.BooleanSupplier;
import java.util.function.BiConsumer;
public final class TouchpadService<C>{
    private final TouchpadDomain<C> domain;
    public TouchpadService(TouchpadDomain<C> d){domain=d;}
    public int theme(C c){return domain.theme(c);}
    public void start(C c){domain.start(c);}
    public void refresh(C c){domain.refresh(c);}
    public boolean binderConnected(){return domain.binderConnected();}
    public void requestBinder(C c){domain.requestBinder(c);}
    public void onBinder(Runnable r){domain.onBinder(r);}
    public void removeBinder(Runnable r){domain.removeBinder(r);}
    public LegacyStatusRecord status(){return domain.status();}
    public int[] mouse(int t,float a,float b){return domain.mouse(t,a,b);}
    public void key(int c,int m){domain.key(c,m);}
    public void ascii(String t){domain.ascii(t);}
    public void paste(boolean c){domain.paste(c);}
    public int toggleInput(){return domain.toggleInput();}
    public void back(){domain.back();}
    public void home(){domain.home();}
    public void moveCursor(float x,float y,boolean p){domain.moveCursor(x,y,p);}
    public int rightClick(int x,int y){return domain.rightClick(x,y);}
    public boolean blackoutActive(){return domain.blackoutActive();}
    public void toggleBlackout(C c){domain.toggleBlackout(c);}
    public void copyText(C c,String t){domain.copyText(c,t);}
    public TouchpadTextKind textKind(String text){return domain.textKind(text);}
    public TouchpadInputSession<C> inputSession(ExecutorService io,BooleanSupplier destroyed,BiConsumer<Integer,int[]> result){
        return new TouchpadInputSession<>(domain,io,destroyed,result);
    }
    public TouchpadGestureService gestureSession(){return new TouchpadGestureService();}
}
