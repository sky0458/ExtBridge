package android.view;
public class MotionEvent extends InputEvent {
    public static final int ACTION_UP=1,ACTION_CANCEL=3,ACTION_HOVER_MOVE=7,ACTION_SCROLL=8,TOOL_TYPE_FINGER=1,TOOL_TYPE_MOUSE=3,AXIS_HSCROLL=10,AXIS_VSCROLL=9;
    public static class PointerProperties {public int id,toolType;}
    public static class PointerCoords {public float x,y,pressure,size;public void setAxisValue(int axis,float v){}}
    public static MotionEvent obtain(long down,long time,int action,int count,PointerProperties[] properties,PointerCoords[] coords,int meta,int button,float xp,float yp,int device,int edge,int source,int flags){return new MotionEvent();}
    public void recycle(){}
    public void setActionButton(int b){}
}
