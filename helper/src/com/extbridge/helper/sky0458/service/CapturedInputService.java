package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.CapturedMotionDomain;
import com.extbridge.helper.sky0458.model.CapturedDelta;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.LongConsumer;
public final class CapturedInputService {
    private final CapturedMotionDomain domain;
    public CapturedInputService(CapturedMotionDomain domain){this.domain=domain;}
    public void reset(){domain.reset();}
    public boolean current(long token){return domain.current(token);}
    public void move(float x,float y,ExecutorService exec,LongConsumer exit){
        if(x==0f&&y==0f)return;
        long token=domain.offer(x,y);
        if(token==0)return;
        try{
            exec.execute(()->{
                try{
                    while(!exec.isShutdown()){
                        CapturedDelta delta=domain.drain(token);
                        if(delta==null)return;
                        if(!domain.sendMove(token,delta)){
                            long generation=domain.exit(token);
                            if(generation!=0&&exit!=null)exit.accept(generation);
                            return;
                        }
                    }
                }catch(Throwable ignored){}
                finally{domain.finish(token);}
            });
        }catch(RejectedExecutionException rejected){domain.reject(token);}
    }
    public boolean command(int action,float a1,float a2,float a3,ExecutorService exec){
        long token=domain.epoch();
        try{exec.execute(()->domain.send(token,action,a1,a2,a3));return true;}
        catch(RejectedExecutionException rejected){return false;}
    }
}
