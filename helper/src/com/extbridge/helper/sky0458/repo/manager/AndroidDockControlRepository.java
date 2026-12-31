package com.extbridge.helper.sky0458.repo.manager;
import android.content.Context;
import com.extbridge.helper.sky0458.model.BridgeRuntimeHooks;
import com.extbridge.helper.sky0458.repo.DockControlRepository;
import java.util.function.*;
public final class AndroidDockControlRepository implements DockControlRepository<Context>{
    private final Supplier<BridgeRuntimeHooks> hooks;
    private final Function<Context,Boolean> get;
    private final BiConsumer<Context,Boolean> put;
    public AndroidDockControlRepository(Supplier<BridgeRuntimeHooks> hooks,Function<Context,Boolean> get,BiConsumer<Context,Boolean> put){this.hooks=hooks;this.get=get;this.put=put;}
    public Boolean liveValue(){BridgeRuntimeHooks current=hooks.get();return current==null?null:current.dockAutoHide();}
    public boolean preference(Context ctx){return get.apply(ctx);}
    public void write(Context ctx,boolean v){put.accept(ctx,v);}
    public void apply(boolean enabled){BridgeRuntimeHooks current=hooks.get();if(current!=null)current.setDockAutoHide(enabled);}
}
