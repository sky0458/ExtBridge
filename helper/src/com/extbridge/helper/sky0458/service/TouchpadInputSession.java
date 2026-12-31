package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.TouchpadDomain;
import com.extbridge.helper.sky0458.domain.TouchpadQueueDomain;
import java.util.concurrent.ExecutorService;
import java.util.function.BooleanSupplier;
import java.util.function.BiConsumer;
/** Preserves the old single-thread FIFO, including required held-release on Activity teardown. */
public final class TouchpadInputSession<C>{
    private final TouchpadDomain<C> domain;
    private final TouchpadQueueDomain queue=new TouchpadQueueDomain();
    private final ExecutorService io;
    private final BooleanSupplier destroyed;
    private final BiConsumer<Integer,int[]> result;
    public TouchpadInputSession(TouchpadDomain<C> domain,ExecutorService io,BooleanSupplier destroyed,BiConsumer<Integer,int[]> result){
        this.domain=domain;this.io=io;this.destroyed=destroyed;this.result=result;
    }
    private void report(int type,int[] xy){if(xy!=null&&xy.length>=2)result.accept(type,xy);}
    public void send(int type,float a,float b){
        if(destroyed.getAsBoolean()||io.isShutdown())return;
        queue.command(type);
        if(type==0){
            if(!queue.offer(a,b))return;
            try{
                io.execute(()->{
                    try{
                        while(!destroyed.getAsBoolean()&&!io.isShutdown()){
                            float[] delta=queue.drain();if(delta==null)return;
                            report(0,domain.mouse(0,delta[0],delta[1]));
                        }
                    }finally{queue.finish();}
                });
            }catch(Throwable ignored){queue.rejected();}
            return;
        }
        try{io.execute(()->{if(!destroyed.getAsBoolean())report(type,domain.mouse(type,a,b));});}catch(Throwable ignored){}
    }
    public void releaseHeld(boolean locked,Runnable releaseUi){
        if(!queue.releaseHeld(locked))return;
        releaseUi.run();
        // Do not skip when destroyed. The release queues behind old LEFT_DOWN.
        try{io.execute(()->{try{domain.mouse(4,0f,0f);}catch(Throwable ignored){}});}catch(Throwable ignored){}
    }
}
