package com.extbridge.helper.sky0458.repo.manager;
import android.content.Context;
import android.os.IBinder;
import com.extbridge.helper.sky0458.repo.ControlCommandRepository;
import java.util.function.*;
/** Actual Android Binder verification and typed command ports wired by HelperApplication. */
public final class AndroidControlCommandRepository implements ControlCommandRepository<IBinder,Context>{
    @FunctionalInterface public interface Split{void call(int action,int arg,String pkg,String cls);}
    private final String desc;
    private final BooleanSupplier stopping;
    private final Consumer<IBinder> bind;
    private final Consumer<Context> start,refresh,exit;
    private final Function<Context,Boolean> dockValue;
    private final BiConsumer<Context,Boolean> dock;
    private final IntSupplier toggle;
    private final Runnable rebuild,home;
    private final IntUnaryOperator mirrorSide,mirror,rotation;
    private final Split split;
    public AndroidControlCommandRepository(String desc,BooleanSupplier stopping,Consumer<IBinder> bind,Consumer<Context> start,
            Consumer<Context> refresh,Consumer<Context> exit,Function<Context,Boolean> dockValue,BiConsumer<Context,Boolean> dock,
            IntSupplier toggle,Runnable rebuild,Runnable home,IntUnaryOperator mirrorSide,IntUnaryOperator mirror,IntUnaryOperator rotation,Split split){
        this.desc=desc;this.stopping=stopping;this.bind=bind;this.start=start;this.refresh=refresh;this.exit=exit;this.dockValue=dockValue;
        this.dock=dock;this.toggle=toggle;this.rebuild=rebuild;this.home=home;this.mirrorSide=mirrorSide;this.mirror=mirror;this.rotation=rotation;this.split=split;
    }
    public boolean stopping(){return stopping.getAsBoolean();}
    public boolean live(IBinder b){return b.pingBinder();}
    public boolean descriptor(IBinder b)throws Exception{return desc.equals(b.getInterfaceDescriptor());}
    public void bind(IBinder b){bind.accept(b);}
    public void start(Context c){start.accept(c);}
    public void refresh(Context c){refresh.accept(c);}
    public void exit(Context c){exit.accept(c);}
    public boolean dockEnabled(Context c){return dockValue.apply(c);}
    public void dock(Context c,boolean v){dock.accept(c,v);}
    public int toggleInput(){return toggle.getAsInt();}
    public void rebuild(){rebuild.run();}
    public void home(){home.run();}
    public int mirrorSide(int m){return mirrorSide.applyAsInt(m);}
    public int mirror(int m){return mirror.applyAsInt(m);}
    public void split(int a,int arg,String p,String c){split.call(a,arg,p,c);}
    public int rotate(int n){return rotation.applyAsInt(n);}
}
