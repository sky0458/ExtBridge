package com.extbridge.daemon.repo.manager;
import android.os.SystemClock;
import android.view.*;
import com.extbridge.daemon.model.InjectionOutcome;
/** Original actual KeyEvent pair and character-map adapter, using the single explicit-target injector. */
public final class AndroidKeyboardEvents {
    private final AndroidInputEventRepository events;
    public AndroidKeyboardEvents(AndroidInputEventRepository events){this.events=events;}
    public InjectionOutcome keyPair(int target,int code,int meta){
        long tDown=SystemClock.uptimeMillis();
        KeyEvent kd=new KeyEvent(tDown,tDown,KeyEvent.ACTION_DOWN,code,0,meta,KeyCharacterMap.VIRTUAL_KEYBOARD,0,KeyEvent.FLAG_FROM_SYSTEM,InputDevice.SOURCE_KEYBOARD);
        InjectionOutcome down=events.invokeDetailed(kd,target,2);
        if(target>0&&!down.stamped)return down;
        long tUp=Math.max(tDown,SystemClock.uptimeMillis());
        KeyEvent ku=new KeyEvent(tDown,tUp,KeyEvent.ACTION_UP,code,0,meta,KeyCharacterMap.VIRTUAL_KEYBOARD,0,KeyEvent.FLAG_FROM_SYSTEM,InputDevice.SOURCE_KEYBOARD);
        InjectionOutcome up=events.invokeDetailed(ku,target,2);
        return new InjectionOutcome(down.accepted,down.stamped&&up.stamped);
    }
    public void ascii(int target,String text){
        KeyCharacterMap kcm=KeyCharacterMap.load(KeyCharacterMap.VIRTUAL_KEYBOARD);
        KeyEvent[] evs=kcm.getEvents(text.toCharArray());if(evs==null)return;
        for(KeyEvent ev:evs){
            InjectionOutcome result=events.invokeDetailed(ev,target,0);
            if(target>0&&!result.stamped)return;
        }
    }
    public void backFallback(int target,java.util.function.Function<String[],String> shell){shell.apply(new String[]{"cmd","input","-d",String.valueOf(target),"keyevent","4"});}
}
