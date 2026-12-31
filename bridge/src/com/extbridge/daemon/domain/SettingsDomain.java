package com.extbridge.daemon.domain;

import com.extbridge.daemon.repo.SettingsRepository;
import java.util.*;
import java.util.regex.Pattern;

/** The unchanged CSV and per-app rule semantics, without Android/global state. */
public final class SettingsDomain {
    public static final class Config {
        public int w,h,dpi,fullscreen,rotation,sideMode;
        public float fps;
        public boolean hasUserConf;
        public Config(int w,int h,int dpi,float fps,int fullscreen,int rotation,int sideMode,boolean user){
            this.w=w;this.h=h;this.dpi=dpi;this.fps=fps;this.fullscreen=fullscreen;this.rotation=rotation;this.sideMode=sideMode;this.hasUserConf=user;
        }
    }
    public static final class Rules {
        public final Map<String,Integer> entries;
        public final boolean rewrite;
        Rules(Map<String,Integer> entries,boolean rewrite){this.entries=entries;this.rewrite=rewrite;}
    }
    private static final Pattern PKG = Pattern.compile("^[a-zA-Z0-9_]+(\\.[a-zA-Z0-9_]+)+$");
    public interface DisplayValidation {boolean validDims(int w,int h);float clampFps(float fps,float fallback);int normalizeRotation(int rotation);}
    private final SettingsRepository repo;
    private final DisplayValidation display;
    public SettingsDomain(SettingsRepository repo,DisplayValidation display){this.repo=repo;this.display=display;}
    public Config load(Config defaults) {
        String line=repo.readConfig();
        if(line==null)return null;
        return parse(line,defaults,display);
    }
    public void save(Config conf) {repo.writeConfig(format(conf));}
    public Rules loadRules(){
        List<String> lines=repo.readAppRules();
        if(lines==null){
            Map<String,Integer> defaults=new LinkedHashMap<>();
            defaults.put("com.phoenix.read",1);
            return new Rules(defaults,true);
        }
        return parseRules(lines);
    }
    public void saveRules(Map<String,Integer> rules){repo.writeAppRules(formatRules(rules));}
    public static Config parse(String line,Config defaults,DisplayValidation display) {
        Config c=new Config(defaults.w,defaults.h,defaults.dpi,defaults.fps,defaults.fullscreen,defaults.rotation,defaults.sideMode,defaults.hasUserConf);
        try {
            String[] p=line.trim().split(",");
            if(p.length>=4){
                int w=Integer.parseInt(p[0].trim()),h=Integer.parseInt(p[1].trim()),d=Integer.parseInt(p[2].trim());
                float fps=Float.parseFloat(p[3].trim());
                if(display.validDims(w,h)&&d>=80&&d<=640){
                    c.w=w;c.h=h;c.dpi=d;c.fps=display.clampFps(fps,60);c.hasUserConf=true;
                }
                if(p.length>=5)c.fullscreen=Integer.parseInt(p[4].trim())!=0?1:0;
                if(p.length>=6)c.rotation=display.normalizeRotation(Integer.parseInt(p[5].trim()));
                // Existing column 7 is always persisted as 0; startup never enters mirror mode.
                if(p.length>=8){int m=Integer.parseInt(p[7].trim());if(m>=0&&m<=3)c.sideMode=m;}
            }
        } catch(RuntimeException ignored){/* preserve original prefix parsing and defaults */}
        return c;
    }
    public static String format(Config c){return c.w+","+c.h+","+c.dpi+","+c.fps+","+c.fullscreen+","+c.rotation+",0,"+c.sideMode+"\n";}
    private static boolean validPkg(String p){return p!=null&&p.length()>=3&&p.length()<=160&&PKG.matcher(p).matches();}
    public static Rules parseRules(List<String> lines){
        Map<String,Integer> map=new LinkedHashMap<>();
        boolean prune=false;
        for(String line:lines){
            try{
                String t=line.trim();int eq=t.indexOf('=');
                if(eq<=0)continue;
                String pkg=t.substring(0,eq).trim();if(!validPkg(pkg))continue;
                int m=Integer.parseInt(t.substring(eq+1).trim());
                if(m==1||m==2){if(map.size()<512||map.containsKey(pkg))map.put(pkg,m);}
                else if(m==3)prune=true;
            }catch(RuntimeException ignored){}
        }
        return new Rules(map,prune);
    }
    public static String formatRules(Map<String,Integer> rules){
        StringBuilder b=new StringBuilder();
        for(Map.Entry<String,Integer> e:rules.entrySet())
            if(validPkg(e.getKey())&&e.getValue()!=null&&(e.getValue()==1||e.getValue()==2))
                b.append(e.getKey()).append('=').append(e.getValue()).append('\n');
        return b.toString();
    }
}
