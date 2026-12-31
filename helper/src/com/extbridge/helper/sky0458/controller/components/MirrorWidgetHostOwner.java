package com.extbridge.helper.sky0458.controller.components;
import android.content.Context;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetHost;
import com.extbridge.helper.sky0458.model.MirrorOptions;
/** Actual Android AppWidget view-host lifetime. Not a preference or binding authority. */
public final class MirrorWidgetHostOwner{
    private final Context context;
    private AppWidgetManager manager;
    private AppWidgetHost host;
    private boolean listening;
    public MirrorWidgetHostOwner(Context context){this.context=context;}
    public void ensure(){
        if(manager==null)manager=AppWidgetManager.getInstance(context);
        if(host==null)host=new AppWidgetHost(context.getApplicationContext(),MirrorOptions.WIDGET_HOST_ID);
    }
    public AppWidgetManager manager(){return manager;}
    public AppWidgetHost host(){return host;}
    public boolean deleteExisting(int id){if(host==null)return false;host.deleteAppWidgetId(id);return true;}
    public void startIfNeeded(int left,int right){
        if((left>0||right>0)&&host!=null&&!listening){
            try{host.startListening();listening=true;}catch(Throwable ignored){}
        }
    }
    public void stop(){if(listening&&host!=null){try{host.stopListening();}catch(Throwable ignored){}listening=false;}}
}
