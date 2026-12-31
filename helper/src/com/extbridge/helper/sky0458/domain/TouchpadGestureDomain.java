package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.TouchpadGestureResult;
/** MotionEvent decoded by the UI; physical input only produces legacy v1 commands. */
public final class TouchpadGestureDomain{
    private int mode;
    private long downTime,twoFingerDownTime,lastTapUpTime;
    private boolean twoFingerScrolled;
    private float lastX,lastY,last2X,last2Y,totalMove,scrollV,scrollH;
    public void reset(){mode=0;}
    private static float dist(float x,float y){return (float)Math.hypot(x,y);}
    private static float clamp(float v,float lo,float hi){return Math.max(lo,Math.min(hi,v));}
    public TouchpadGestureResult event(int action,int count,long now,float x,float y,float x2,float y2,int width,float rawDensity,int virtW,float speed,boolean dragLocked){
        TouchpadGestureResult r=new TouchpadGestureResult();
        float density=Math.max(1f,rawDensity),tapSlop=8f*rawDensity,twoSlop=20f*rawDensity,stepV=16f*rawDensity,stepH=20f*rawDensity,
                cap=18f*rawDensity,floor=.2f*rawDensity,rail=26f*rawDensity;
        r.handled=true;
        switch(action){
            case 0: // DOWN
                downTime=now;lastX=x;lastY=y;totalMove=scrollV=scrollH=0f;r.visual(x,y);
                if(!dragLocked&&now-lastTapUpTime<240L){r.send(3,0f,0f);mode=3;}
                else if(x>=width-rail&&width>rail*3f)mode=4;
                else mode=1;
                break;
            case 5: // POINTER_DOWN
                if(count==2){if(mode==3)r.send(4,0f,0f);mode=2;twoFingerDownTime=now;twoFingerScrolled=false;
                    last2X=(x+x2)*.5f;last2Y=(y+y2)*.5f;scrollV=scrollH=totalMove=0f;}
                break;
            case 2: // MOVE
                r.visual(x,y);
                if(mode==1||mode==3){
                    float dx=x-lastX,dy=y-lastY;lastX=x;lastY=y;float distance=dist(dx,dy);totalMove+=distance;
                    if(distance>floor){
                        float padW=Math.max(320f,width-rail),portraitGain=clamp((virtW/padW)*.65f,1f,2.1f),dpiNorm=2f/density;
                        float accel=speed*dpiNorm*portraitGain*(1f+Math.min(distance,cap)*(.045f/density));
                        r.send(0,dx*accel,dy*accel);
                    }
                }else if(mode==4){
                    float dx=x-lastX,dy=y-lastY;lastX=x;lastY=y;totalMove+=dist(dx,dy);scrollV+=dy/stepV;
                    if(Math.abs(scrollV)>=.25f){r.send(5,0f,scrollV);scrollV=0f;}
                }else if(mode==2&&count>=2){
                    float cx=(x+x2)*.5f,cy=(y+y2)*.5f,dx=cx-last2X,dy=cy-last2Y;
                    last2X=cx;last2Y=cy;totalMove+=dist(dx,dy);scrollV+=dy/stepV;scrollH+=dx/stepH;
                    if(Math.abs(scrollV)>=.30f||Math.abs(scrollH)>=.30f){twoFingerScrolled=true;r.send(5,-scrollH,scrollV);scrollV=scrollH=0f;}
                }
                break;
            case 6: // POINTER_UP
                if(mode==2&&!twoFingerScrolled&&now-twoFingerDownTime<360L&&totalMove<twoSlop){r.rightClick=true;mode=0;}
                break;
            case 1: // UP
                r.visual(-1f,-1f);
                if(mode==3)r.send(4,0f,0f);
                else if((mode==1||mode==4)&&now-downTime<270L&&totalMove<tapSlop){
                    if(dragLocked){r.clearDragLock=true;r.send(4,0f,0f);}
                    else{r.send(1,0f,0f);lastTapUpTime=now;}
                }
                mode=0;break;
            case 3: // CANCEL
                r.visual(-1f,-1f);if(mode==3)r.send(4,0f,0f);mode=0;break;
            default:r.handled=false;break;
        }
        return r;
    }
}
