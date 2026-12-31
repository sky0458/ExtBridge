package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.OnboardingDomain;
public final class OnboardingService<C>{
    private final OnboardingDomain<C> d;
    public OnboardingService(OnboardingDomain<C> d){this.d=d;}
    public boolean notif(C c){return d.notif(c);}
    public boolean overlay(C c){return d.overlay(c);}
    public boolean a11y(C c){return d.a11y(c);}
    public boolean all(C c){return d.all(c);}
    public boolean startupDone(C c){return d.startupDone(c);}
    public void completeStartup(C c){d.completeStartup(c);}
    public boolean firstNotifPrompt(C c){return d.firstNotifPrompt(c);}
    public boolean requestNotifPopup(C c){return d.requestNotifPopup(c);}
    public boolean showDevGuide(C c,boolean force){return d.showDevGuide(c,force);}
}
