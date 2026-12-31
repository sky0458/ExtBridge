package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.repo.CorePermissionsRepository;
import com.extbridge.helper.sky0458.repo.OnboardingPreferencesRepository;
import com.extbridge.helper.sky0458.model.OnboardingFlag;
import com.extbridge.helper.sky0458.protocol.ManifestComponents;
public final class OnboardingDomain<C>{
    private final CorePermissionsRepository<C> perms;
    private final OnboardingPreferencesRepository<C> prefs;
    public OnboardingDomain(CorePermissionsRepository<C> p,OnboardingPreferencesRepository<C> s){perms=p;prefs=s;}
    public boolean notif(C c){return !perms.notifRuntimeDenied(c)&&perms.notificationsEnabled(c);}
    public boolean overlay(C c){return perms.overlayAllowed(c);}
    public boolean a11y(C c){
        if(perms.accessibilityRunning())return true;
        try{
            if(perms.accessibilityEnabled(c)!=1)return false;
            String enabled=perms.enabledAccessibilityServices(c),pkg=perms.packageName(c);
            return enabled!=null&&(enabled.contains(pkg+"/.NavAssistService")||enabled.contains(pkg+"/"+ManifestComponents.NAV_ASSIST));
        }catch(Throwable ignored){return false;}
    }
    public boolean all(C c){return notif(c)&&overlay(c)&&a11y(c);}
    public boolean startupDone(C c){return prefs.get(c,OnboardingFlag.STARTUP_DONE);}
    public void completeStartup(C c){prefs.mark(c,OnboardingFlag.STARTUP_DONE);}
    public boolean firstNotifPrompt(C c){return perms.notifRuntimeDenied(c)&&!prefs.get(c,OnboardingFlag.NOTIF_ASKED);}
    public boolean requestNotifPopup(C c){
        if(!perms.notifRuntimeDenied(c))return false;
        boolean can=!prefs.get(c,OnboardingFlag.NOTIF_ASKED)||perms.notificationRationale(c);
        prefs.mark(c,OnboardingFlag.NOTIF_ASKED);return can;
    }
    public boolean showDevGuide(C c,boolean force){
        if(force||prefs.get(c,OnboardingFlag.DEV_GUIDE_DONE))return false;
        prefs.mark(c,OnboardingFlag.DEV_GUIDE_DONE);return true;
    }
}
