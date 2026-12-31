package com.extbridge.daemon.repo.manager;
import android.app.ActivityOptions;
import android.content.*;
import java.lang.reflect.Method;
import java.util.function.*;
import com.extbridge.daemon.repo.AppCompatRepository;
/** Prepares the original package launch intent before rule changes; invokes only after the explicit restart. */
public final class AndroidAppCompatLaunchRepository{
    private final Supplier<Context> ctx;private final Supplier<Object> atm;private final Supplier<Method> start;
    private final BiFunction<Integer,Integer,ActivityOptions> options;
    public AndroidAppCompatLaunchRepository(Supplier<Context> context,Supplier<Object> atm,Supplier<Method> start,BiFunction<Integer,Integer,ActivityOptions> options){
        ctx=context;this.atm=atm;this.start=start;this.options=options;
    }
    public AppCompatRepository.LaunchTarget prepare(String pkg){
        Intent intent=ctx.get()==null?null:ctx.get().getPackageManager().getLaunchIntentForPackage(pkg);
        if(intent==null)return null;
        return (displayId,mode)->{
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            ActivityOptions opts=options.apply(displayId,mode);
            start.get().invoke(atm.get(),null,"com.android.shell",null,intent,null,null,null,0,0,null,opts.toBundle());
        };
    }
}
