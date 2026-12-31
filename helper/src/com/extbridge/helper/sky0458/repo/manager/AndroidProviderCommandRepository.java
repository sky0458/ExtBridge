package com.extbridge.helper.sky0458.repo.manager;
import com.extbridge.helper.sky0458.repo.ProviderCommandRepository;
import android.content.Context;
import android.content.Intent;
import android.os.IBinder;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
/** Android Binder descriptor and sync broadcast transport; composition supplies existing lifecycle owners. */
public final class AndroidProviderCommandRepository implements ProviderCommandRepository<IBinder,Context>{
    private final BooleanSupplier stopping;
    private final Consumer<IBinder> binder;
    private final Consumer<Context> start,refresh;
    private final Consumer<Boolean> edge;
    private final String descriptor;
    public AndroidProviderCommandRepository(BooleanSupplier stopping,Consumer<IBinder> binder,
        Consumer<Context> start,Consumer<Context> refresh,Consumer<Boolean> edge,String descriptor){
        this.stopping=stopping;this.binder=binder;this.start=start;this.refresh=refresh;this.edge=edge;this.descriptor=descriptor;
    }
    public boolean stopping(){return stopping.getAsBoolean();}
    public boolean matchesLiveDescriptor(IBinder b){
        if(b!=null&&b.pingBinder()){
            try{return descriptor.equals(b.getInterfaceDescriptor());}catch(Throwable ignored){}
        }
        return false;
    }
    public void installBinder(IBinder b){binder.accept(b);}
    public void ensureStarted(Context c){start.accept(c);}
    public void refresh(Context c){refresh.accept(c);}
    public void broadcastSync(Context ctx){
        try{
            Intent syncIntent=new Intent("com.extbridge.helper.sky0458.STATE_SYNC").setPackage(ctx.getPackageName());
            ctx.sendBroadcast(syncIntent);
        }catch(Throwable ignored){}
    }
    public void edgeCapture(boolean entered){edge.accept(entered);}
}
