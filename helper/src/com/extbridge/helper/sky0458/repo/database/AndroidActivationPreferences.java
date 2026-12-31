package com.extbridge.helper.sky0458.repo.database;
import com.extbridge.helper.sky0458.model.ActivationPreferenceFlag;
import android.content.Context;
import android.content.SharedPreferences;
import com.extbridge.helper.sky0458.repo.ActivationPreferences;
public final class AndroidActivationPreferences implements ActivationPreferences {
    private final SharedPreferences prefs;
    public AndroidActivationPreferences(Context ctx){prefs=ctx==null?null:ctx.getApplicationContext().getSharedPreferences("extbridge_prefs",Context.MODE_PRIVATE);}
    private static String key(ActivationPreferenceFlag flag){
        switch(flag){case AUTO_ROOT:return "auto_root_enabled";case AUTO_SHIZUKU:return "auto_shizuku_enabled";default:return "auto_close_wifi_adb";}
    }
    public boolean enabled(ActivationPreferenceFlag flag){return prefs!=null&&prefs.getBoolean(key(flag),false);}
    public void set(ActivationPreferenceFlag flag,boolean enabled){if(prefs!=null)prefs.edit().putBoolean(key(flag),enabled).apply();}
}
