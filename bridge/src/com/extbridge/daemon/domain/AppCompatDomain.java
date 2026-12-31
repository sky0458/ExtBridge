package com.extbridge.daemon.domain;
import java.util.*;
import com.extbridge.daemon.model.AppRuleSnapshot;
import com.extbridge.daemon.repo.AppCompatRepository;
/** Owns app rules, remembered overrides and explicit reset/restart behavior. No startup-wide reset. */
public final class AppCompatDomain {
    private final AppCompatRepository repo;
    private final HashMap<String,Integer> rules=new HashMap<>(),overrides=new HashMap<>();
    public AppCompatDomain(AppCompatRepository repo){this.repo=repo;}
    public void load(){
        synchronized(rules){
            AppRuleSnapshot loaded=repo.load();rules.clear();rules.putAll(loaded.entries);if(loaded.rewrite)save();
        }
    }
    private void save(){repo.save(new LinkedHashMap<>(rules));}
    public int mode(String pkg){
        if(!TaskAuthorityDomain.validPackage(pkg))return 0;
        synchronized(rules){Integer v=rules.get(pkg);return v==null?0:v;}
    }
    public Map<String,Integer> modes(){synchronized(rules){return new LinkedHashMap<>(rules);}}
    public void removeDeprecatedFreeform(String pkg){
        synchronized(rules){if(Integer.valueOf(3).equals(rules.get(pkg))){rules.remove(pkg);save();}}
    }
    public boolean set(String pkg,int mode,int restart){
        if(!shouldCompatOverridePkg(pkg))return false;
        AppCompatRepository.LaunchTarget launch=null;try{launch=repo.prepare(pkg);}catch(Throwable ignored){}
        boolean applied=false;
        synchronized(rules){
            if(mode==0){rules.remove(pkg);applied=true;}
            else if(rules.size()<512||rules.containsKey(pkg)){rules.put(pkg,mode);applied=true;}
            if(applied)save();
        }
        if(applied){
            if(restart==1&&launch!=null)repo.shell("am","force-stop",pkg);
            applyAppModeCompat(pkg,mode,true);
            if(restart==1&&launch!=null&&repo.desktopId()>0&&repo.mirrorMode()!=1)try{launch.relaunch(repo.desktopId(),mode);}catch(Throwable ignored){}
            repo.notifyHelper();
        }
        return applied;
    }
    public void resetAll(){
        HashSet<String> all=new HashSet<>();
        synchronized(rules){all.addAll(rules.keySet());rules.clear();save();}
        synchronized(overrides){all.addAll(overrides.keySet());overrides.clear();}
        for(String p:all)resetCompatForPkg(p);
        healStrayCompatOverrides(true);repo.notifyHelper();
    }
    private void resetCompatForPkg(String pkg) {
        if (!TaskAuthorityDomain.validPackage(pkg)) return;
        String qp = pkg.replace("'", "");
        repo.shell("sh", "-c", "am compat reset-all --no-kill '" + qp
                + "' >/dev/null 2>&1 || am compat reset-all '" + qp + "' >/dev/null 2>&1");
    }

    private void healStrayCompatOverrides(boolean resetConfiguredToo) {
        try {
            HashSet<String> toReset = new HashSet<>();
            toReset.add("com.tencent.mm");
            toReset.add("com.quark.browser");
            toReset.add("com.xunmeng.pinduoduo");
            toReset.add("com.ss.android.ugc.aweme");
            toReset.add("com.baidu.netdisk");
            String dump = repo.shell("sh", "-c",
                    "dumpsys platform_compat 2>/dev/null | grep -E 'ChangeId\\((254631730|310816437|236283604|265464455|263259275);'");
            if (dump != null) {
                for (String line : dump.split("\n")) {
                    int idx = line.indexOf("packageOverrides={");
                    if (idx < 0) continue;
                    int start = idx + "packageOverrides={".length();
                    int end = line.indexOf('}', start);
                    if (end <= start) continue;
                    String inner = line.substring(start, end);
                    for (String kv : inner.split(",")) {
                        int eq = kv.indexOf('=');
                        if (eq <= 0) continue;
                        String pkg = kv.substring(0, eq).trim();
                        if (TaskAuthorityDomain.validPackage(pkg)) toReset.add(pkg);
                    }
                }
            }
            if (!resetConfiguredToo) {
                synchronized (rules) {
                    for (Map.Entry<String, Integer> e : rules.entrySet()) {
                        int m = e.getValue() == null ? 0 : e.getValue();
                        if (m == 1 || m == 2) toReset.remove(e.getKey());
                    }
                }
            }
            for (String pkg : toReset) {
                resetCompatForPkg(pkg);
            }
        } catch (Throwable ignored) {}
    }

    public static boolean shouldCompatOverridePkg(String pkg) {
        if (!TaskAuthorityDomain.validPackage(pkg)) return false;
        return !"android".equals(pkg)
                && !"com.extbridge.helper.sky0458".equals(pkg)
                && !"com.android.settings".equals(pkg)
                && !"com.android.systemui".equals(pkg)
                && !"com.miui.home".equals(pkg)
                && !"com.miui.securitycenter".equals(pkg);
    }

    public void applyAppModeCompat(String pkg, int mode, boolean forceApply) {
        if (!shouldCompatOverridePkg(pkg)) return;
        if (mode == 0 || mode == 3) {
            boolean wasOverridden;
            synchronized (overrides) {
                wasOverridden = overrides.remove(pkg) != null;
            }
            if (wasOverridden || forceApply) {
                resetCompatForPkg(pkg);
            }
            return;
        }
        synchronized (overrides) {
            Integer prev = overrides.get(pkg);
            if (!forceApply && prev != null && prev == mode) return;
            overrides.put(pkg, mode);
        }
        // Execute one `am compat` command per process (argv, no multi-command `sh -c` loop)
        // so a single slow command never kills the shell mid-loop.
        if (mode == 1) {
            String[] enableIds = {"254631730", "310816437", "265464455", "263259275", "208648326", "174042936"};
            String[] disableIds = {"265452344", "236283604"};
            for (String ch : enableIds) {
                repo.shell("am", "compat", "enable", "--no-kill", ch, pkg);
            }
            for (String ch : disableIds) {
                repo.shell("am", "compat", "disable", "--no-kill", ch, pkg);
            }
        } else {
            // mode == 2: portrait/phone ratio compat
            String[] disableIds = {"254631730", "310816437", "265464455"};
            String[] enableIds = {"265452344", "236283604"};
            for (String ch : disableIds) {
                repo.shell("am", "compat", "disable", "--no-kill", ch, pkg);
            }
            for (String ch : enableIds) {
                repo.shell("am", "compat", "enable", "--no-kill", ch, pkg);
            }
        }
    }

    public void resetAppFullscreenCompatAll() {
        ArrayList<String> pkgs;
        synchronized (overrides) {
            if (overrides.isEmpty()) return;
            pkgs = new ArrayList<>(overrides.keySet());
            overrides.clear();
        }
        for (String pkg : pkgs) {
            resetCompatForPkg(pkg);
        }
    }
}
