package com.extbridge.helper.sky0458.repo.database;
import android.content.Context;
import android.content.SharedPreferences;
import com.extbridge.helper.sky0458.repo.UiThemePreferences;
public final class AndroidUiThemePreferences implements UiThemePreferences {
    private final SharedPreferences prefs;
    public AndroidUiThemePreferences(Context ctx){prefs=ctx.getSharedPreferences("extbridge_ui_prefs",Context.MODE_PRIVATE);}
    public int get(){return prefs.getInt("theme_mode",0);}
    public void set(int value){prefs.edit().putInt("theme_mode",value).apply();}
}
