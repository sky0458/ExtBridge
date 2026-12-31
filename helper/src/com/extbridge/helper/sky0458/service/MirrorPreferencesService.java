package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.MirrorPreferencesDomain;
import java.util.List;
public final class MirrorPreferencesService {
    private final MirrorPreferencesDomain domain;
    public MirrorPreferencesService(MirrorPreferencesDomain domain){this.domain=domain;}
    public String rawPresets(){return domain.rawPresets();}
    public List<String> presets(){return domain.presets();}
    public void presets(List<String> v){domain.presets(v);}
    public String memo(){return domain.memo();}
    public void memo(String s){domain.memo(s);}
    public int widget(int slot){return domain.widget(slot);}
    public void widget(int slot,int id){domain.widget(slot,id);}
    public String theme(){return domain.theme();}
    public void theme(String s){domain.theme(s);}
    public int customBg(){return domain.customBg();}
    public void customBg(int c){domain.customBg(c);}
    public int speed(){return domain.speed();}
    public void speed(int s){domain.speed(s);}
    public int ratio(int slot){return domain.ratio(slot);}
    public void ratio(int slot,int r){domain.ratio(slot,r);}
    public boolean dock(){return domain.dock();}
    public void dock(boolean s){domain.dock(s);}
}
