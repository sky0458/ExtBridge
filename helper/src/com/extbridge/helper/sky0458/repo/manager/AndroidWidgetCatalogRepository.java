package com.extbridge.helper.sky0458.repo.manager;
import android.appwidget.AppWidgetHost;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.util.DisplayMetrics;
import com.extbridge.helper.sky0458.model.MirrorOptions;
import com.extbridge.helper.sky0458.model.WidgetAllocation;
import com.extbridge.helper.sky0458.model.WidgetCatalogItem;
import com.extbridge.helper.sky0458.repo.WidgetCatalogRepository;
import java.util.*;
public final class AndroidWidgetCatalogRepository implements WidgetCatalogRepository<Context,AppWidgetProviderInfo,Drawable,AppWidgetHost>{
    public List<WidgetCatalogItem<AppWidgetProviderInfo,Drawable>> list(Context ctx){
        List<AppWidgetProviderInfo> providers=AppWidgetManager.getInstance(ctx).getInstalledProviders();
        PackageManager pm=ctx.getPackageManager();
        List<WidgetCatalogItem<AppWidgetProviderInfo,Drawable>> out=new ArrayList<>();
        if(providers==null)return out;
        for(AppWidgetProviderInfo info:providers){
            String title=info.loadLabel(pm);if(title==null)title=info.provider.getShortClassName();
            String pkg=info.provider.getPackageName(),app=pkg;Drawable icon=null;
            try{app=pm.getApplicationLabel(pm.getApplicationInfo(pkg,0)).toString();}catch(Throwable ignored){}
            try{icon=info.loadIcon(ctx,DisplayMetrics.DENSITY_HIGH);if(icon==null)icon=pm.getApplicationIcon(pkg);}catch(Throwable ignored){}
            out.add(new WidgetCatalogItem<>(info,icon,title,app+" · "+info.minWidth+"×"+info.minHeight+"dp"));
        }
        return out;
    }
    public String label(Context c,int id){
        try{AppWidgetProviderInfo info=info(c,id);if(info==null)return null;String label=info.loadLabel(c.getPackageManager());return label!=null?label:info.provider.getShortClassName();}catch(Throwable ignored){return null;}
    }
    public AppWidgetProviderInfo info(Context c,int id){return AppWidgetManager.getInstance(c).getAppWidgetInfo(id);}
    public AppWidgetHost host(Context c){return new AppWidgetHost(c.getApplicationContext(),MirrorOptions.WIDGET_HOST_ID);}
    public WidgetAllocation<AppWidgetHost> allocate(Context c,AppWidgetProviderInfo info){
        AppWidgetHost host=host(c);int id=host.allocateAppWidgetId();boolean bound=false;
        try{bound=AppWidgetManager.getInstance(c).bindAppWidgetIdIfAllowed(id,info.provider);}catch(Throwable ignored){}
        return new WidgetAllocation<>(host,id,bound);
    }
    public void delete(AppWidgetHost host,int id){try{host.deleteAppWidgetId(id);}catch(Throwable ignored){}}
}
