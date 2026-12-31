package com.extbridge.daemon.service;
import java.util.Map;
import com.extbridge.daemon.domain.AppCompatDomain;
public final class AppCompatService{
    private final AppCompatDomain domain;
    public AppCompatService(AppCompatDomain domain){this.domain=domain;}
    public static boolean allowedPackage(String pkg){return AppCompatDomain.shouldCompatOverridePkg(pkg);}
    public void load(){domain.load();}
    public int mode(String pkg){return domain.mode(pkg);}
    public Map<String,Integer> modes(){return domain.modes();}
    public void clearFreeform(String pkg){domain.removeDeprecatedFreeform(pkg);}
    public boolean set(String pkg,int mode,int restart){return domain.set(pkg,mode,restart);}
    public void apply(String pkg,int mode,boolean force){domain.applyAppModeCompat(pkg,mode,force);}
    public void restoreOwned(){domain.resetAppFullscreenCompatAll();}
    public void resetAll(){domain.resetAll();}
}
