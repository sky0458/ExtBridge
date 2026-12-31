package com.extbridge.helper.sky0458.controller;
import android.view.MotionEvent;
import android.view.InputDevice;
import com.extbridge.helper.sky0458.service.CapturedInputService;
import java.util.concurrent.ExecutorService;
import java.util.function.LongConsumer;
/** Android event boundary with original v1 action numbers and relative axis fallback. */
public final class CapturedPointerController {
    private final CapturedInputService service;
    public CapturedPointerController(CapturedInputService service){this.service=service;}
    public void reset(){service.reset();}
    public boolean current(long token){return service.current(token);}
    public boolean handle(MotionEvent ev,ExecutorService exec,LongConsumer exit){
        if(ev==null||exec==null||exec.isShutdown())return false;
        int act=ev.getActionMasked();
        if(act==MotionEvent.ACTION_MOVE||act==MotionEvent.ACTION_HOVER_MOVE){
            float x=ev.getAxisValue(MotionEvent.AXIS_RELATIVE_X),y=ev.getAxisValue(MotionEvent.AXIS_RELATIVE_Y);
            if(x==0f&&y==0f&&(ev.getSource()&InputDevice.SOURCE_MOUSE_RELATIVE)==InputDevice.SOURCE_MOUSE_RELATIVE){x=ev.getX();y=ev.getY();}
            service.move(x,y,exec,exit);return true;
        }
        if(act==MotionEvent.ACTION_DOWN||act==MotionEvent.ACTION_BUTTON_PRESS){
            int btn=ev.getActionButton();
            if(btn==0||btn==MotionEvent.BUTTON_PRIMARY)return service.command(1,0f,0f,0f,exec);
            if(btn==MotionEvent.BUTTON_SECONDARY||btn==MotionEvent.BUTTON_TERTIARY)return service.command(6,btn,0f,0f,exec);
        }
        if(act==MotionEvent.ACTION_UP||act==MotionEvent.ACTION_BUTTON_RELEASE){
            int btn=ev.getActionButton();
            if(btn==0||btn==MotionEvent.BUTTON_PRIMARY)return service.command(2,0f,0f,0f,exec);
            if(btn==MotionEvent.BUTTON_SECONDARY||btn==MotionEvent.BUTTON_TERTIARY)return service.command(7,btn,0f,0f,exec);
        }
        if(act==MotionEvent.ACTION_SCROLL){
            service.command(4,ev.getAxisValue(MotionEvent.AXIS_HSCROLL),0f,ev.getAxisValue(MotionEvent.AXIS_VSCROLL),exec);
            return true;
        }
        return false;
    }
}
