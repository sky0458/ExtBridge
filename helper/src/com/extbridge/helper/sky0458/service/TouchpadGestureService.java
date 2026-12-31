package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.TouchpadGestureDomain;
import com.extbridge.helper.sky0458.model.TouchpadGestureResult;
public final class TouchpadGestureService{
    private final TouchpadGestureDomain domain=new TouchpadGestureDomain();
    public void reset(){domain.reset();}
    public TouchpadGestureResult event(int action,int count,long now,float x,float y,float x2,float y2,int width,float density,int virt,float speed,boolean locked){
        return domain.event(action,count,now,x,y,x2,y2,width,density,virt,speed,locked);
    }
}
