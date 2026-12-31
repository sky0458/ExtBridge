package com.extbridge.helper.sky0458.repo.database;
import android.content.Context;
import android.content.SharedPreferences;
import com.extbridge.helper.sky0458.repo.OnboardingPreferencesRepository;
import com.extbridge.helper.sky0458.model.OnboardingFlag;
public final class AndroidOnboardingPreferences implements OnboardingPreferencesRepository<Context>{
    private SharedPreferences prefs(Context c){return c.getSharedPreferences("extbridge_onboarding",Context.MODE_PRIVATE);}
    private String key(OnboardingFlag f){switch(f){case STARTUP_DONE:return "startup_perms_done";case NOTIF_ASKED:return "notif_asked";default:return "dev_guide_done";}}
    public boolean get(Context c,OnboardingFlag f){return prefs(c).getBoolean(key(f),false);}
    public void mark(Context c,OnboardingFlag f){prefs(c).edit().putBoolean(key(f),true).apply();}
}
