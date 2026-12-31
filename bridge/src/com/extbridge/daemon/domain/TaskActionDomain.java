package com.extbridge.daemon.domain;
import java.util.*;
import com.extbridge.daemon.model.*;
import com.extbridge.daemon.repo.*;
/** Actual task launch/switch/minimize/fullscreen policy with selected-target authority and neutral platform facts. */
public final class TaskActionDomain{
    private final TaskActionRuntimeRepository repo;private final TaskActionPlatformRepository platform;
    private volatile long lastHomeSanitize,homeInterval=15000L;
    public TaskActionDomain(TaskActionRuntimeRepository repo,TaskActionPlatformRepository platform){this.repo=repo;this.platform=platform;}
    public boolean launchComponent(String pkg,String cls){
        try{
            if(repo.desktopId()<=0||!platform.available()||!platform.launchAvailable())return false;
            if(!repo.allowedLaunch(pkg,cls))return false;
            boolean launcher="com.extbridge.helper.sky0458".equals(pkg)&&"com.extbridge.helper.sky0458.LauncherActivity".equals(cls);
            int splitRoute=repo.routeLaunch(pkg,cls,launcher);if(splitRoute>=0)return splitRoute==1;
            int preTid=launcher?repo.launcherTask():repo.findTask(pkg);
            if(preTid>0){int wm=repo.windowMode(preTid);if(wm!=1&&wm!=0)repo.fullscreen(preTid,true);}
            int mode=repo.mode(pkg);repo.applyCompat(pkg,mode,false);
            boolean rc=platform.launchComponent(pkg,cls,repo.desktopId(),mode);
            if(repo.schedulerAvailable()){
                int target=repo.desktopId();
                if(repo.inputMode()!=0&&target>0)repo.postFocus(()->{if(repo.mirrorMode()==0&&repo.desktopId()==target&&repo.inputMode()!=0)repo.focus(target);},120L);
                repo.postLease(()->enforceRunningExtTasksFullscreen(repo.fullscreenPolicy()),180L);
            }
            return rc;
        }catch(Throwable t){t.printStackTrace();return false;}
    }
    public boolean switchToTask(int taskId,String pkg){
        if(repo.desktopId()<=0)return false;
        String safePkg=TaskAuthorityDomain.validPackage(pkg)?pkg:null;
        if(safePkg!=null&&TaskAuthorityDomain.protectedTask(safePkg)&&!"com.android.settings".equals(safePkg))return false;
        int safeTid=taskId>0&&repo.allowedTask(taskId,safePkg,false)?taskId:-1;
        if(safeTid<=0&&safePkg==null)return false;
        int mode=repo.mode(safePkg);
        try{
            if(repo.routeSwitch(safeTid,safePkg))return true;
            repo.applyCompat(safePkg,mode,false);
            if(safeTid>0&&platform.available()){
                platform.move(safeTid,repo.desktopId());
                int prior=repo.windowMode(safeTid);repo.fullscreen(safeTid,prior!=1&&prior!=0);
                if(platform.recents(safeTid,repo.desktopId(),mode)){
                    if(repo.schedulerAvailable())repo.postLease(()->enforceRunningExtTasksFullscreen(repo.fullscreenPolicy()),180L);
                    return true;
                }
            }
        }catch(Throwable ignored){}
        try{if(safePkg!=null&&platform.launchPackage(safePkg,repo.desktopId(),mode))return true;}catch(Throwable ignored){}
        return false;
    }
    public int setLiveMode(int taskId,String pkg,int enableFreeform){
        if(repo.desktopId()<=0||!platform.available())return -1;
        String safePkg=TaskAuthorityDomain.validPackage(pkg)?pkg:null;
        int tid=taskId>0&&repo.allowedTask(taskId,safePkg,false)?taskId:(safePkg!=null?repo.findTask(safePkg):-1);
        boolean current=tid>0&&repo.windowMode(tid)==5;
        boolean want=enableFreeform<0?!current:enableFreeform!=0;
        if(want)return -2;
        if(repo.splitActive()&&safePkg!=null)repo.detachSplit(safePkg,tid);
        if(safePkg!=null){repo.clearDeprecatedFreeform(safePkg);repo.applyCompat(safePkg,repo.mode(safePkg),true);}
        if(tid>0){
            platform.move(tid,repo.desktopId());repo.fullscreen(tid,true);
            try{platform.recents(tid,repo.desktopId(),1);}catch(Throwable ignored){}
            repo.notifyHelper();return 0;
        }
        if(safePkg!=null&&AppCompatDomain.shouldCompatOverridePkg(safePkg)&&platform.packageLaunchAvailable()){
            try{if(platform.launchPackage(safePkg,repo.desktopId(),1)){repo.notifyHelper();return 0;}}catch(Throwable ignored){}
        }
        return -1;
    }
    public boolean remove(int taskId){
        if(!repo.allowedTask(taskId,null,true))return false;
        boolean ok=repo.removeRaw(taskId);
        if(ok&&repo.splitActive())repo.detachSplit(null,taskId);else if(ok)repo.notifyHelper();
        return ok;
    }
    public boolean minimize(int taskId,String pkg){
        if(repo.desktopId()<=0||repo.mirrorMode()!=0)return false;
        if(repo.splitActive())repo.exitSplit(false);
        int tid=repo.launcherTask();
        if(tid>0&&platform.available()){
            try{
                int prior=repo.windowMode(tid);repo.fullscreen(tid,prior!=1);
                if(platform.recents(tid,repo.desktopId(),1)){
                    if(repo.schedulerAvailable())repo.postLease(()->enforceRunningExtTasksFullscreen(repo.fullscreenPolicy()),180L);
                    repo.notifyHelper();return true;
                }
            }catch(Throwable ignored){}
        }
        boolean ok=launchComponent("com.extbridge.helper.sky0458","com.extbridge.helper.sky0458.LauncherActivity");
        if(ok)repo.notifyHelper();return ok;
    }
    public boolean helperTopDisplay0(){return platform.helperTopDisplay0();}
    public void rescueSide(int side){
        if(side<=0||side!=repo.sideId()||repo.suspended()||repo.mirrorMode()!=1||!platform.available())return;
        if(platform.rescueSide(side))repo.reassertDisplay0();
    }
    public ArrayList<Integer> collect(int vd){
        ArrayList<Integer> ids=new ArrayList<>();if(vd<=0)return ids;
        try{
            List<RunningTaskFact> running=platform.running();
            if(running!=null)for(int i=running.size()-1;i>=0;i--){
                RunningTaskFact t=running.get(i);
                if(t.displayId!=vd||"com.extbridge.helper.sky0458".equals(t.pkg)||TaskAuthorityDomain.protectedTask(t.pkg))continue;
                if(t.taskId>0&&!ids.contains(t.taskId))ids.add(t.taskId);
            }
        }catch(Throwable ignored){}
        return ids;
    }
    public void moveExisting(int tid,int display){platform.move(tid,display);}
    public void enforceRunningExtTasksFullscreen(boolean enforceCompat) {
        if (repo.desktopId() <= 0 || !platform.available() || repo.mirrorMode() != 0) return;
        try {
            boolean splitOn;
            int emptySlot;
            String s0Pkg, s1Pkg;
            int s0Tid, s1Tid;
            com.extbridge.daemon.model.SplitDesktopState state=repo.splitState();
            splitOn=state.active;emptySlot=state.emptySlot;s0Pkg=state.slot0;s1Pkg=state.slot1;s0Tid=state.task0;s1Tid=state.task1;
            List<RunningTaskFact> running=platform.running();
            if (running == null) return;
            if (splitOn && (repo.uptime() - repo.lastSplitAction()) > 2600L) {
                boolean s0Vis = s0Pkg.isEmpty();
                boolean s1Vis = s1Pkg.isEmpty();
                for (RunningTaskFact t : running) {
                    if (t == null) continue;
                    if (t.displayId != repo.desktopId()) continue;
                    if (!t.visible) continue;
                    String p = t.pkg;
                    int tid = t.taskId;
                    if (!s0Pkg.isEmpty() && (s0Pkg.equals(p) || (s0Tid > 0 && tid == s0Tid))) s0Vis = true;
                    if (!s1Pkg.isEmpty() && (s1Pkg.equals(p) || (s1Tid > 0 && tid == s1Tid))) s1Vis = true;
                }
                if (!s0Vis && !s1Vis) {
                    repo.exitSplit(false);
                    return;
                } else if (!s0Vis && !s0Pkg.isEmpty()) {
                    repo.detachSplit(s0Pkg, s0Tid);
                    return;
                } else if (!s1Vis && !s1Pkg.isEmpty()) {
                    repo.detachSplit(s1Pkg, s1Tid);
                    return;
                }
            }
            for (RunningTaskFact t : running) {
                if (t == null) continue;
                int did = t.displayId;
                if (did != repo.desktopId()) continue;
                String pkg = t.pkg;
                int tid = t.taskId;
                boolean isLauncher = t.launcher;
                if (splitOn) {
                    if ((tid > 0 && (tid == s0Tid || tid == s1Tid))
                            || (!pkg.isEmpty() && (pkg.equals(s0Pkg) || pkg.equals(s1Pkg)))) {
                        continue;
                    }
                    if (isLauncher && emptySlot >= 0) {
                        continue;
                    }
                }
                int wmode = t.windowMode;
                if (isLauncher) {
                    if (tid > 0 && wmode != 1 && wmode != 0) {
                        repo.fullscreen(tid, true);
                    }
                    continue;
                }
                // Rescue any non-split DeX task left in Freeform (5) or Multi-Window (6) back to Fullscreen (1)
                if (tid > 0 && wmode != 1 && wmode != 0) {
                    repo.fullscreen(tid, true);
                    wmode = 1;
                }
                if (!enforceCompat || !AppCompatDomain.shouldCompatOverridePkg(pkg)) continue;
                int mode = repo.mode(pkg);
                repo.applyCompat(pkg, mode, false);
            }
        } catch (Throwable ignored) {}
    }
    public void sanitizeSystemHomeTasks(boolean checkCreatedDisplayConfig) {
        if(repo.suspended()||repo.externalId()<=0)return;
        long now = repo.uptime();
        if (!checkCreatedDisplayConfig && (now - lastHomeSanitize < homeInterval)) return;

        int disp0Count = 0;
        boolean hasOurVirtualDisplayLeak = false;
        boolean homeTopOnDisp0 = false;
        boolean seenTopOnDisp0 = false;
        ArrayList<Integer> leakedTaskIds = new ArrayList<>();
        ArrayList<Integer> dupDisp0TaskIds = new ArrayList<>();

        try {
            List<RunningTaskFact> running=platform.running();
            if (running != null) {
                for (RunningTaskFact t : running) {
                    if (t == null) continue;
                    String pkg = t.pkg;
                    int did = t.displayId;
                    if (did == 0 && !seenTopOnDisp0) {
                        seenTopOnDisp0 = true;
                        homeTopOnDisp0 = "com.miui.home".equals(pkg);
                    }
                    if (!"com.miui.home".equals(pkg)) continue;
                    int tid = t.taskId;
                    boolean isOurVd = (repo.desktopId() > 0 && did == repo.desktopId()) || (repo.sideId() > 0 && did == repo.sideId());
                    if (isOurVd || (checkCreatedDisplayConfig && did > 0 && (repo.externalId() <= 0 || did != repo.externalId()))) {
                        hasOurVirtualDisplayLeak = true;
                        if (tid > 0) leakedTaskIds.add(tid);
                    } else if (did == 0) {
                        String topCls=t.topClass,baseCls=t.baseClass;
                        boolean isLauncherTask = topCls.contains("Launcher") || baseCls.contains("Launcher")
                                || (topCls.isEmpty() && baseCls.isEmpty());
                        if (isLauncherTask) {
                            disp0Count++;
                            if (disp0Count > 1 && tid > 0) dupDisp0TaskIds.add(tid);
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}

        boolean staleCreatedConfig = false;
        if (checkCreatedDisplayConfig && !hasOurVirtualDisplayLeak && dupDisp0TaskIds.isEmpty()) {
            staleCreatedConfig = hasStaleMiuiHomeCreatedConfig();
        }

        if (!hasOurVirtualDisplayLeak && dupDisp0TaskIds.isEmpty() && !staleCreatedConfig) {
            homeInterval = 15000L;
            return;
        }

        lastHomeSanitize = now;
        homeInterval = Math.min(60000L, homeInterval * 2L);
        System.out.println("EXTBRIDGE_SANITIZE_MIUI_HOME leaked=" + hasOurVirtualDisplayLeak
                + " dup0=" + dupDisp0TaskIds.size()
                + " staleCfg=" + staleCreatedConfig
                + " homeTop0=" + homeTopOnDisp0);

        for (int tid : leakedTaskIds) {
            repo.removeRaw(tid);
        }
        for (int tid : dupDisp0TaskIds) {
            repo.removeRaw(tid);
        }

        repo.shell("am", "force-stop", "com.miui.home");
        if (homeTopOnDisp0) {
            repo.shell("am", "start",
                    "-a", "android.intent.action.MAIN",
                    "-c", "android.intent.category.HOME",
                    "--display", "0");
        }
    }
    private boolean hasStaleMiuiHomeCreatedConfig() {
        try {
            String dump = repo.shell("dumpsys", "activity", "com.miui.home");
            if (dump == null || dump.isEmpty()) return false;
            int from = 0;
            while (true) {
                int cIdx = dump.indexOf("created_config:", from);
                if (cIdx < 0) break;
                int endIdx = dump.indexOf("override_config:", cIdx);
                String seg = (endIdx > cIdx)
                        ? dump.substring(cIdx, endIdx)
                        : dump.substring(cIdx, Math.min(dump.length(), cIdx + 2048));
                int mIdx = seg.indexOf("MiuiConfiguration");
                if (mIdx >= 0) {
                    int dIdx = seg.indexOf("displayId:", mIdx);
                    if (dIdx >= 0) {
                        int p = dIdx + "displayId:".length();
                        while (p < seg.length() && seg.charAt(p) == ' ') p++;
                        int q = p;
                        while (q < seg.length() && Character.isDigit(seg.charAt(q))) q++;
                        if (q > p) {
                            int cfgDid = Integer.parseInt(seg.substring(p, q));
                            if (cfgDid != 0 && (repo.externalId() <= 0 || cfgDid != repo.externalId())) return true;
                        }
                    }
                }
                from = cIdx + 15;
            }
        } catch (Throwable ignored) {}
        return false;
    }
}
