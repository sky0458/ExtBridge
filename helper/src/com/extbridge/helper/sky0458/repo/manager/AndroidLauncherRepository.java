package com.extbridge.helper.sky0458.repo.manager;
import android.app.Activity;
import android.app.ActivityOptions;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.icu.text.Transliterator;
import android.view.ViewGroup;
import com.extbridge.helper.sky0458.model.LauncherApp;
import com.extbridge.helper.sky0458.repo.LauncherRepository;
import com.extbridge.helper.sky0458.protocol.ManifestComponents;
import java.util.*;
/** Real installed launcher inventory and original display-specific ActivityOptions fallback. */
public final class AndroidLauncherRepository implements LauncherRepository<Activity,Drawable,Bitmap,ViewGroup>{
    private final Backend<Activity,Bitmap,ViewGroup> backend;
    public AndroidLauncherRepository(Backend<Activity,Bitmap,ViewGroup> b){backend=b;}
    public Backend<Activity,Bitmap,ViewGroup> backend(){return backend;}
    public List<LauncherApp<Drawable>> queryApps(Activity ctx){
        PackageManager pm=ctx.getPackageManager();
        Intent q=new Intent(Intent.ACTION_MAIN,null);q.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> ris=pm.queryIntentActivities(q,0);Collections.sort(ris,new ResolveInfo.DisplayNameComparator(pm));
        Transliterator hanLatin=null;
        try{hanLatin=Transliterator.getInstance("Han-Latin; NFD; [:Nonspacing Mark:] Remove; NFC");}catch(Throwable ignored){}
        List<LauncherApp<Drawable>> out=new ArrayList<>(ris.size());
        for(ResolveInfo ri:ris){
            if(ri.activityInfo==null)continue;
            String pkg=ri.activityInfo.packageName,cls=ri.activityInfo.name;
            if(ctx.getPackageName().equals(pkg)&&ManifestComponents.LAUNCHER.equals(cls))continue;
            String label=String.valueOf(ri.loadLabel(pm)),pinyin=null;Drawable icon=null;
            if(hanLatin!=null&&!label.isEmpty())try{pinyin=hanLatin.transliterate(label.toLowerCase(Locale.ROOT));}catch(Throwable ignored){}
            try{icon=ri.loadIcon(pm);}catch(Throwable ignored){}
            out.add(new LauncherApp<>(label,pkg,cls,pinyin,null,icon));
        }
        return out;
    }
    private Intent intent(String pkg,String cls){
        Intent i=new Intent(Intent.ACTION_MAIN);
        i.addCategory(Intent.CATEGORY_LAUNCHER);i.setComponent(new ComponentName(pkg,cls));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);return i;
    }
    public void launchSettings(Activity ctx,String pkg,String cls,Runnable notice){
        try{
            Intent i=intent(pkg,cls);ActivityOptions opts=ActivityOptions.makeBasic();opts.setLaunchDisplayId(0);
            notice.run();ctx.startActivity(i,opts.toBundle());
        }catch(Throwable ignored){}
    }
    public void worker(Runnable command){new Thread(command,"ExtAppLaunch").start();}
    public void launchExternal(Activity ctx,String pkg,String cls,int display,int mode,Runnable daemonFallback){
        ctx.runOnUiThread(()->{
            try{
                Intent i=intent(pkg,cls);ActivityOptions opts=ActivityOptions.makeBasic();opts.setLaunchDisplayId(display);
                try{if(mode==1)opts.getClass().getMethod("setLaunchWindowingMode",int.class).invoke(opts,1);}catch(Throwable ignored){}
                ctx.startActivity(i,opts.toBundle());
            }catch(Throwable t){new Thread(daemonFallback).start();}
        });
    }
    public void launchDefault(Activity ctx,String pkg,String cls){ctx.runOnUiThread(()->{try{ctx.startActivity(intent(pkg,cls));}catch(Throwable ignored){}});}
}
