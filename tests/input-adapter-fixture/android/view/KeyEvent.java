package android.view;
/** HOST FIXTURE ONLY. No Android system effect. */
public class KeyEvent extends InputEvent{
    public static final int ACTION_DOWN=0,ACTION_UP=1,FLAG_FROM_SYSTEM=8;
    public final long downTime,eventTime;public final int action,keyCode,meta;
    public KeyEvent(long d,long e,int action,int code,int repeat,int meta,int device,int scan,int flags,int source){downTime=d;eventTime=e;this.action=action;this.keyCode=code;this.meta=meta;}
}
