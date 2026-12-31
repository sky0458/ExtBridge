package com.extbridge.helper.sky0458.repo.manager;
import android.appwidget.AppWidgetHost;
import android.content.Context;
import com.extbridge.helper.sky0458.model.MirrorOptions;
import com.extbridge.helper.sky0458.repo.MirrorWidgetEffectsRepository;
import java.util.function.IntPredicate;
public final class AndroidMirrorWidgetEffectsRepository implements MirrorWidgetEffectsRepository<Context>{
    private final IntPredicate hostedDelete;private final Runnable changed;
    public AndroidMirrorWidgetEffectsRepository(IntPredicate hostedDelete,Runnable changed){this.hostedDelete=hostedDelete;this.changed=changed;}
    public void delete(Context c,int id){
        try{if(!hostedDelete.test(id))new AppWidgetHost(c.getApplicationContext(),MirrorOptions.WIDGET_HOST_ID).deleteAppWidgetId(id);}catch(Throwable ignored){}
    }
    public void changed(){changed.run();}
}
