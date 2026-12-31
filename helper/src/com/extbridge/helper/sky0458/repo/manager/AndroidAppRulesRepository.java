package com.extbridge.helper.sky0458.repo.manager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import com.extbridge.helper.sky0458.model.AppRuleFact;
import com.extbridge.helper.sky0458.repo.AppRulesRepository;
import java.util.*;
import java.util.function.Supplier;
public final class AndroidAppRulesRepository implements AppRulesRepository<Context,Drawable>{
    private final Supplier<Map<String,Integer>> modes;
    public AndroidAppRulesRepository(Supplier<Map<String,Integer>> modes){this.modes=modes;}
    public Map<String,Integer> modes(){return modes.get();}
    public List<AppRuleFact<Drawable>> query(Context c){
        PackageManager pm=c.getPackageManager();
        Intent q=new Intent(Intent.ACTION_MAIN,null).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> ris=pm.queryIntentActivities(q,0);
        Set<String> seen=new HashSet<>();List<AppRuleFact<Drawable>> out=new ArrayList<>();
        for(ResolveInfo ri:ris){
            if(ri.activityInfo==null)continue;
            String pkg=ri.activityInfo.packageName;
            if(c.getPackageName().equals(pkg)||!seen.add(pkg))continue;
            String label=String.valueOf(ri.loadLabel(pm));if(label.codePoints().allMatch(cp->Character.isWhitespace(cp)||Character.isSpaceChar(cp)))label=pkg;
            Drawable icon=null;try{icon=ri.loadIcon(pm);}catch(Throwable ignored){}
            out.add(new AppRuleFact<>(pkg,label,icon,0));
        }
        return out;
    }
}
