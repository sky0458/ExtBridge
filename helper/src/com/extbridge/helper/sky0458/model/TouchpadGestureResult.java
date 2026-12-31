package com.extbridge.helper.sky0458.model;
import java.util.ArrayList;
import java.util.List;
public final class TouchpadGestureResult{
    public static final class Command{public final int type;public final float a,b;public Command(int t,float a,float b){type=t;this.a=a;this.b=b;}}
    public final List<Command> commands=new ArrayList<>();
    public boolean handled,visualUpdate,clearDragLock,rightClick;
    public float x=-1f,y=-1f;
    public void send(int type,float a,float b){commands.add(new Command(type,a,b));}
    public void visual(float x,float y){visualUpdate=true;this.x=x;this.y=y;}
}
