package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.repo.TouchpadRepository;
import com.extbridge.helper.sky0458.model.LegacyStatusRecord;
import com.extbridge.helper.sky0458.model.TouchpadTextKind;
public final class TouchpadDomain<C>{
    private final TouchpadRepository<C> repo;
    public TouchpadDomain(TouchpadRepository<C> repo){this.repo=repo;}
    public int theme(C c){return repo.backend().theme(c);}
    public void start(C c){repo.backend().start(c);}
    public void refresh(C c){repo.backend().refresh(c);}
    public boolean binderConnected(){return repo.backend().binderConnected();}
    public void requestBinder(C c){repo.backend().requestBinder(c);}
    public void onBinder(Runnable r){repo.backend().onBinder(r);}
    public void removeBinder(Runnable r){repo.backend().removeBinder(r);}
    public LegacyStatusRecord status(){return repo.backend().status();}
    public int[] mouse(int t,float a,float b){return repo.backend().mouse(t,a,b);}
    public void key(int c,int m){repo.backend().key(c,m);}
    public void ascii(String t){repo.backend().ascii(t);}
    public void paste(boolean c){repo.backend().paste(c);}
    public int toggleInput(){return repo.backend().toggleInput();}
    public void back(){repo.backend().back();}
    public void home(){repo.backend().home();}
    public void moveCursor(float x,float y,boolean p){repo.backend().moveCursor(x,y,p);}
    public int rightClick(int x,int y){return repo.backend().rightClick(x,y);}
    public boolean blackoutActive(){return repo.backend().blackoutActive();}
    public void toggleBlackout(C c){repo.backend().toggleBlackout(c);}
    public void copyText(C c,String t){repo.copyText(c,t);}
    public TouchpadTextKind textKind(String text){
        if(text.isEmpty())return TouchpadTextKind.ENTER;
        for(int i=0;i<text.length();i++){char c=text.charAt(i);if(c<0x20||c>0x7e)return TouchpadTextKind.CLIPBOARD;}
        return TouchpadTextKind.ASCII;
    }
}
