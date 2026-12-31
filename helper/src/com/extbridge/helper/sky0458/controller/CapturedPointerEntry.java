package com.extbridge.helper.sky0458.controller;
import android.view.MotionEvent;
import java.util.concurrent.ExecutorService;
import java.util.function.LongConsumer;
/** One capture-generation controller shared by overlay and transparent fallback Activity. */
public final class CapturedPointerEntry{
    private static CapturedPointerController pointer;
    private static Runnable note;
    private CapturedPointerEntry(){}
    public static void install(CapturedPointerController value,Runnable noteCaptured){
        pointer=java.util.Objects.requireNonNull(value);note=java.util.Objects.requireNonNull(noteCaptured);
    }
    public static void reset(){pointer.reset();}
    public static boolean current(long token){return pointer.current(token);}
    public static boolean handle(MotionEvent ev,ExecutorService exec,LongConsumer callback){
        if(ev==null||exec==null||exec.isShutdown())return false;
        note.run();
        return pointer.handle(ev,exec,callback);
    }
}
