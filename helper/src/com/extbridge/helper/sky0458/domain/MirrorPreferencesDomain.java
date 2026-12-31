package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.MirrorOptions;
import com.extbridge.helper.sky0458.repo.MirrorPreferencesRepository;
import java.util.*;

public final class MirrorPreferencesDomain {
    private static final String PRESETS="mirror_preset_slots",MIGRATED="migrated_screendim_v340",MEMO="mirror_memo_text",
            THEME="mirror_theme_id",BG="mirror_custom_bg",SPEED="mirror_cursor_speed_idx",DOCK="dock_auto_hide";
    private static final String DEFAULT_MEMO="• 点击控制台可随时编辑便签文字\n• 支持虚拟触控板点按滑控小组件";
    private final MirrorPreferencesRepository repo;
    public MirrorPreferencesDomain(MirrorPreferencesRepository repo){this.repo=repo;}
    public String rawPresets(){
        String raw=repo.string(PRESETS,MirrorOptions.DEFAULT_PRESETS);
        if(!repo.bool(MIGRATED,false)){
            String current=repo.string(PRESETS,null);
            if(current!=null&&!current.trim().isEmpty()&&!Arrays.asList(current.split(",")).contains("screendim")){
                raw=current.trim()+",screendim";repo.write(Map.of(PRESETS,raw,MIGRATED,true));
            }else repo.write(Map.of(MIGRATED,true));
        }
        return raw==null||raw.trim().isEmpty()?MirrorOptions.DEFAULT_PRESETS:raw;
    }
    public List<String> presets(){
        List<String> list=new ArrayList<>();
        for(String value:rawPresets().split(",")){String key=value.trim();if(!key.isEmpty()&&MirrorOptions.validPreset(key))list.add(key);}
        if(list.isEmpty())list.addAll(Arrays.asList(MirrorOptions.DEFAULT_PRESETS.split(",")));
        return list;
    }
    public void presets(List<String> slots){
        List<String> valid=new ArrayList<>();
        if(slots!=null)for(String value:slots){String key=value!=null?value.trim():"";if(!key.isEmpty()&&MirrorOptions.validPreset(key))valid.add(key);}
        repo.write(Map.of(PRESETS,valid.isEmpty()?MirrorOptions.DEFAULT_PRESETS:String.join(",",valid)));
    }
    public String memo(){String value=repo.string(MEMO,DEFAULT_MEMO);return value!=null?value:"";}
    public void memo(String value){repo.write(Map.of(MEMO,value!=null?value:""));}
    public int widget(int slot){return repo.integer(slot==0?"mirror_widget_left_id":"mirror_widget_right_id",-1);}
    public void widget(int slot,int id){repo.write(Map.of(slot==0?"mirror_widget_left_id":"mirror_widget_right_id",id));}
    public String theme(){String v=repo.string(THEME,"night");return v!=null&&!v.isEmpty()?v:"night";}
    public void theme(String value){repo.write(Map.of(THEME,value!=null?value:"night"));}
    public int customBg(){return repo.integer(BG,0xFF1E293B);}
    public void customBg(int color){repo.write(Map.of(THEME,"custom",BG,0xFF000000|(color&0x00FFFFFF)));}
    private static int clamp(int value,int max){return Math.max(0,Math.min(max-1,value));}
    public int speed(){return clamp(repo.integer(SPEED,2),MirrorOptions.SPEED_MULTS.length);}
    public void speed(int idx){repo.write(Map.of(SPEED,clamp(idx,MirrorOptions.SPEED_MULTS.length)));}
    public int ratio(int slot){return clamp(repo.integer(slot==0?"mirror_widget_ratio_l":"mirror_widget_ratio_r",0),MirrorOptions.RATIO_LABELS.length);}
    public void ratio(int slot,int mode){repo.write(Map.of(slot==0?"mirror_widget_ratio_l":"mirror_widget_ratio_r",clamp(mode,MirrorOptions.RATIO_LABELS.length)));}
    public boolean dock(){return repo.bool(DOCK,true);}
    public void dock(boolean enabled){repo.write(Map.of(DOCK,enabled));}
}
