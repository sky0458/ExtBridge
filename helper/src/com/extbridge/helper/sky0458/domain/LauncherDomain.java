package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.repo.LauncherRepository;
import java.util.*;
import java.util.function.Consumer;
/** Legacy desktop app search, layout, app-mode and launch/split policy. */
public final class LauncherDomain<C,I,B,H>{
    private final LauncherRepository<C,I,B,H> repo;
    public LauncherDomain(LauncherRepository<C,I,B,H> r){repo=r;}
    private LauncherRepository.Backend<C,B,H> b(){return repo.backend();}
    public LegacyStatusRecord status(){return b().status();}
    public boolean binderConnected(){return b().binderConnected();}
    public void requestBinder(C c){b().requestBinder(c);}
    public void onBinder(Runnable r){b().onBinder(r);}
    public void removeBinder(Runnable r){b().removeBinder(r);}
    public void start(C c){b().start(c);}
    public void dockHidden(boolean v){b().dockHidden(v);}
    public void setHost(H h,int d){b().setHost(h,d);}
    public void clearHost(H h){b().clearHost(h);}
    public void hostTouch(float x,float y){b().hostTouch(x,y);}
    public void assignSplit(int slot,int tid,String pkg,String cls){b().assignSplit(slot,tid,pkg,cls);}
    public B wallpaper(boolean force){return b().wallpaper(force);}
    public Map<String,Integer> modes(){return b().modes();}
    public void setMode(String pkg,int mode,boolean restart){b().setMode(pkg,mode,restart);}
    public void resetModes(){b().resetModes();}
    public static String normalize(String raw){return raw==null?"":raw.trim().toLowerCase(Locale.ROOT);}
    public static String blob(String label,String pkg,String pinyin){
        StringBuilder sb=new StringBuilder();String lbl=label==null?"":label.toLowerCase(Locale.ROOT);
        sb.append(lbl).append(' ').append(pkg==null?"":pkg.toLowerCase(Locale.ROOT));
        if(pinyin!=null&&!lbl.isEmpty()){
            String py=pinyin.toLowerCase(Locale.ROOT);sb.append(' ').append(py).append(' ').append(py.replace(" ",""));
            StringBuilder initials=new StringBuilder();
            for(String tok:py.split("[\\s\\p{Punct}]+"))if(!tok.isEmpty())initials.append(tok.charAt(0));
            sb.append(' ').append(initials);
        }
        return sb.toString();
    }
    public List<LauncherApp<I>> apps(C c){
        List<LauncherApp<I>> out=new ArrayList<>();
        for(LauncherApp<I> a:repo.queryApps(c))out.add(new LauncherApp<>(a.label,a.pkg,a.cls,a.pinyin,blob(a.label,a.pkg,a.pinyin),a.icon));
        return out;
    }
    public List<LauncherApp<I>> filter(List<LauncherApp<I>> all,String raw){
        String query=normalize(raw);List<LauncherApp<I>> out=new ArrayList<>();
        for(LauncherApp<I> a:all)if(query.isEmpty()||a.searchBlob.contains(query))out.add(a);
        return out;
    }
    public int appMode(Map<String,Integer> modes,String pkg){Integer v=modes!=null?modes.get(pkg):null;return v!=null?v:0;}
    public List<LauncherApp<I>> sortedModes(List<LauncherApp<I>> source,Map<String,Integer> modes){
        List<LauncherApp<I>> out=new ArrayList<>(source);
        out.sort((a,b)->{int ma=appMode(modes,a.pkg)>0?0:1,mb=appMode(modes,b.pkg)>0?0:1;return ma!=mb?ma-mb:String.valueOf(a.label).compareToIgnoreCase(String.valueOf(b.label));});
        return out;
    }
    public static int emptySlot(LegacyStatusRecord s){
        if(s==null||!s.connected||s.splitActive!=1)return -1;
        boolean a=s.splitSlot0Pkg==null||s.splitSlot0Pkg.isEmpty(),b=s.splitSlot1Pkg==null||s.splitSlot1Pkg.isEmpty();
        return a!=b?(a?0:1):-1;
    }
    public LauncherLayout layout(LegacyStatusRecord s,int w,int h,float density){
        boolean single=emptySlot(s)>=0,compact=single||(s.connected&&(w<s.virtW*.88f||h<s.virtH*.88f));
        float dpW=w/Math.max(.5f,density)-(compact?24f:52f);
        int cols=compact?Math.max(3,Math.min(8,Math.round(dpW/108f))):Math.max(5,Math.min(14,Math.round(dpW/165f)));
        return new LauncherLayout(single,compact,cols);
    }
    public void launch(C c,int display,LauncherApp<I> a,Consumer<LegacyStatusRecord> cache,Runnable settingsNotification){
        if(a==null)return;
        if(!b().accessibilityRunning()&&("com.android.settings".equals(a.pkg)||"com.miui.securitycenter".equals(a.pkg))){
            repo.launchSettings(c,a.pkg,a.cls,settingsNotification);return;
        }
        repo.worker(()->{
            try{
                if(display>0){
                    LegacyStatusRecord st=b().status();cache.accept(st);
                    int slot=emptySlot(st);
                    if(slot>=0){b().assignSplit(slot,-1,a.pkg,a.cls);return;}
                    if(b().launchComponent(a.pkg,a.cls))return;
                    int mode=b().prepareAppLaunch(a.pkg);
                    repo.launchExternal(c,a.pkg,a.cls,display,mode,()->b().launchComponent(a.pkg,a.cls));
                    return;
                }
                repo.launchDefault(c,a.pkg,a.cls);
            }catch(Throwable ignored){b().launchComponent(a.pkg,a.cls);}
        });
    }
}
