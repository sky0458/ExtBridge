package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.LauncherDomain;
import com.extbridge.helper.sky0458.model.*;
import java.util.*;
import java.util.function.Consumer;
public final class LauncherService<C,I,B,H>{
    private final LauncherDomain<C,I,B,H> d;
    public LauncherService(LauncherDomain<C,I,B,H> d){this.d=d;}
    public LegacyStatusRecord status(){return d.status();}
    public boolean binderConnected(){return d.binderConnected();}
    public void requestBinder(C c){d.requestBinder(c);}
    public void onBinder(Runnable r){d.onBinder(r);}
    public void removeBinder(Runnable r){d.removeBinder(r);}
    public void start(C c){d.start(c);}
    public void dockHidden(boolean v){d.dockHidden(v);}
    public void setHost(H h,int n){d.setHost(h,n);}
    public void clearHost(H h){d.clearHost(h);}
    public void hostTouch(float x,float y){d.hostTouch(x,y);}
    public void assignSplit(int slot,int tid,String p,String c){d.assignSplit(slot,tid,p,c);}
    public B wallpaper(boolean f){return d.wallpaper(f);}
    public Map<String,Integer> modes(){return d.modes();}
    public void setMode(String p,int m,boolean r){d.setMode(p,m,r);}
    public void resetModes(){d.resetModes();}
    public String normalize(String raw){return LauncherDomain.normalize(raw);}
    public List<LauncherApp<I>> apps(C c){return d.apps(c);}
    public List<LauncherApp<I>> filter(List<LauncherApp<I>> all,String q){return d.filter(all,q);}
    public int appMode(Map<String,Integer> m,String p){return d.appMode(m,p);}
    public List<LauncherApp<I>> sortedModes(List<LauncherApp<I>> apps,Map<String,Integer> m){return d.sortedModes(apps,m);}
    public LauncherLayout layout(LegacyStatusRecord s,int w,int h,float density){return d.layout(s,w,h,density);}
    public void launch(C c,int disp,LauncherApp<I> a,Consumer<LegacyStatusRecord> cache,Runnable notify){d.launch(c,disp,a,cache,notify);}
}
