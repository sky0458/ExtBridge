package com.extbridge.helper.sky0458.repo.database;
import android.content.Context;
import android.content.SharedPreferences;
import com.extbridge.helper.sky0458.repo.MirrorPreferencesRepository;
import java.util.Map;

public final class AndroidMirrorPreferences implements MirrorPreferencesRepository {
    private final SharedPreferences prefs;
    public AndroidMirrorPreferences(Context ctx){
        prefs=ctx==null?null:ctx.getSharedPreferences("ext_prefs",Context.MODE_PRIVATE);
    }
    public String string(String key,String fallback){return prefs==null?fallback:prefs.getString(key,fallback);}
    public int integer(String key,int fallback){return prefs==null?fallback:prefs.getInt(key,fallback);}
    public boolean bool(String key,boolean fallback){return prefs==null?fallback:prefs.getBoolean(key,fallback);}
    public void write(Map<String,Object> changes){
        if(prefs==null)return;
        SharedPreferences.Editor edit=prefs.edit();
        for(Map.Entry<String,Object> e:changes.entrySet()){
            Object value=e.getValue();
            if(value instanceof String)edit.putString(e.getKey(),(String)value);
            else if(value instanceof Integer)edit.putInt(e.getKey(),(Integer)value);
            else if(value instanceof Boolean)edit.putBoolean(e.getKey(),(Boolean)value);
        }
        edit.apply();
    }
}
