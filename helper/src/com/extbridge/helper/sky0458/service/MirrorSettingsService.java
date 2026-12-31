package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.MirrorWidgetEffectsDomain;
import java.util.List;
import java.util.function.Function;
public final class MirrorSettingsService<C>{
    private final Function<C,MirrorPreferencesService> prefs;
    private final MirrorWidgetEffectsDomain<C> effects;
    public MirrorSettingsService(Function<C,MirrorPreferencesService> prefs,MirrorWidgetEffectsDomain<C> effects){this.prefs=prefs;this.effects=effects;}
    public List<String> getMirrorPresetSlots(C c){return prefs.apply(c).presets();}
    public String getMirrorPresetSlotsRaw(C c){return prefs.apply(c).rawPresets();}
    public void setMirrorPresetSlots(C c,List<String> slots){if(c!=null){prefs.apply(c).presets(slots);effects.changed();}}
    public String getMirrorMemoText(C c){return prefs.apply(c).memo();}
    public void setMirrorMemoText(C c,String t){if(c!=null){prefs.apply(c).memo(t);effects.changed();}}
    public int getMirrorWidgetId(C c,int slot){return prefs.apply(c).widget(slot);}
    public void setMirrorWidgetId(C c,int slot,int id){
        if(c==null)return;
        int previous=prefs.apply(c).widget(slot);effects.beforeReplace(c,previous,id);
        prefs.apply(c).widget(slot,id);effects.changed();
    }
    public String getMirrorThemeId(C c){return prefs.apply(c).theme();}
    public void setMirrorThemeId(C c,String id){if(c!=null){prefs.apply(c).theme(id);effects.changed();}}
    public int getMirrorCustomBg(C c){return prefs.apply(c).customBg();}
    public void setMirrorCustomBg(C c,int color){if(c!=null){prefs.apply(c).customBg(color);effects.changed();}}
    public int getMirrorCursorSpeedIdx(C c){return prefs.apply(c).speed();}
    public void setMirrorCursorSpeedIdx(C c,int n){if(c!=null)prefs.apply(c).speed(n);}
    public int getMirrorWidgetRatio(C c,int slot){return prefs.apply(c).ratio(slot);}
    public void setMirrorWidgetRatio(C c,int slot,int mode){if(c!=null){prefs.apply(c).ratio(slot,mode);effects.changed();}}
}
