package com.extbridge.daemon.domain;
import java.util.ArrayList;
import com.extbridge.daemon.model.*;
import com.extbridge.daemon.repo.*;
/** Owns the split lifecycle, both slot identities and the single legacy lock. */
public final class SplitDesktopDomain{
    private final SplitRuntimeRepository repo;private final SplitPlatformRepository platform;
    private final Object lock=new Object();
    private volatile boolean active;private volatile float ratio=.50f;
    private volatile String slot0="",slot1="";private volatile int task0=-1,task1=-1;
    private volatile long lastAction;
    public SplitDesktopDomain(SplitRuntimeRepository repo,SplitPlatformRepository platform){this.repo=repo;this.platform=platform;}
    public boolean active(){return active;}
    public long lastAction(){return lastAction;}
    public int findLauncher(){return platform.findLauncher();}
    public SplitDesktopState state(){synchronized(lock){return new SplitDesktopState(active,ratio,slot0==null?"":slot0,slot1==null?"":slot1,task0,task1,getEmptySplitSlot(),lastAction);}}
    public boolean halfPicker(){synchronized(lock){return active&&getEmptySplitSlot()>=0;}}
    public void exitIfActive(){synchronized(lock){if(active)exitSplitAndRestore(false);}}
    /** -1 = continue original launch; 0/1 = handled with failure/success. */
    public int routeLaunch(String pkg,String cls,boolean launcher){
        synchronized(lock){
            if(active){
                if(launcher){
                    int empty=getEmptySplitSlot();
                    if(empty>=0){syncLauncherForSplit(empty,true);return 1;}
                    ensureLauncherTaskFullscreenInBg();
                }else if(!"com.extbridge.helper.sky0458".equals(pkg)){
                    int slot=matchOrAutoFillSplitSlot(pkg);
                    if(slot>=0)return splitAssign(slot,-1,pkg,cls)?1:0;
                    exitSplitAndRestore(false);
                }
            }
            return -1;
        }
    }
    public boolean routeSwitch(int safeTid,String safePkg){
        synchronized(lock){
            if(active&&safePkg!=null&&!"com.extbridge.helper.sky0458".equals(safePkg)){
                int slot=matchOrAutoFillSplitSlot(safePkg);
                if(slot>=0){
                    lastAction=repo.uptime();
                    if(slot==0){if(safeTid>0)task0=safeTid;slot0=safePkg;}
                    else{if(safeTid>0)task1=safeTid;slot1=safePkg;}
                    relayoutSplitTasks(true);repo.notifyHelper();return true;
                }
                exitSplitAndRestore(false);
            }
            return false;
        }
    }
    private int matchOrAutoFillSplitSlot(String pkg) {
        if (!active || pkg == null || pkg.isEmpty()) return -1;
        if (pkg.equals(slot0)) return 0;
        if (pkg.equals(slot1)) return 1;
        if (slot0 == null || slot0.isEmpty()) return 0;
        if (slot1 == null || slot1.isEmpty()) return 1;
        return -1;
    }

    public void clearSplitState() { synchronized(lock){
        active = false;
        slot0 = "";
        slot1 = "";
        task0 = -1;
        task1 = -1;
    }}

    private void verifySplitSlotAsync(int slot, String pkg) {
        synchronized (lock) {
            if (!active || platform.displayId() <= 0 || pkg == null || pkg.isEmpty()) return;
            String curPkg = (slot == 0) ? slot0 : slot1;
            if (!pkg.equals(curPkg)) return;
            int prevTid = (slot == 0) ? task0 : task1;
            int tid = repo.findTask(pkg);
            if (tid > 0) {
                if (slot == 0) task0 = tid;
                else task1 = tid;
                TaskRect bounds = repo.splitBounds(slot, ratio);
                repo.multiWindow(tid, bounds, prevTid <= 0);
            }
        }
    }

    private int getEmptySplitSlot() {
        if (!active) return -1;
        boolean f0 = slot0 != null && !slot0.isEmpty();
        boolean f1 = slot1 != null && !slot1.isEmpty();
        if (f0 && !f1) return 1;
        if (!f0 && f1) return 0;
        return -1;
    }

    public void ensureLauncherTaskFullscreenInBg() {
        int lTid = platform.findLauncher();
        if (lTid <= 0) return;
        int wm = repo.taskWindowMode(lTid);
        TaskRect b = repo.taskBounds(lTid);
        if (wm == 1 && (b == null || (b.left>=b.right||b.top>=b.bottom)
                || (b.left == 0 && b.top == 0 && (b.right-b.left) == repo.width() && (b.bottom-b.top) == repo.height()))) {
            return;
        }
        repo.fullscreen(lTid, true);
    }

    private void syncLauncherForSplit(int emptySlot, boolean bringFront) {
        if (!active || emptySlot < 0 || platform.displayId() <= 0 || !platform.available()) return;
        TaskRect bounds = repo.splitBounds(emptySlot, ratio);
        int lTid = platform.findLauncher();
        if (lTid > 0) {
            repo.multiWindow(lTid, bounds, bringFront);
            if (bringFront) {
                repo.bringFront(lTid, bounds);
                repo.multiWindow(lTid, bounds, true);
                repo.post(() -> verifySplitLauncherAsync(emptySlot), 180L);
            }
            return;
        }

        if (!bringFront || !platform.launch(null,null,bounds,true)) return;
        repo.post(() -> verifySplitLauncherAsync(emptySlot), 220L);
        repo.post(() -> verifySplitLauncherAsync(emptySlot), 600L);
    }

    private void verifySplitLauncherAsync(int expectedSlot) {
        synchronized (lock) {
            if (!active || platform.displayId() <= 0 || getEmptySplitSlot() != expectedSlot) return;
            int lTid = platform.findLauncher();
            if (lTid > 0) {
                repo.multiWindow(lTid, repo.splitBounds(expectedSlot, ratio), true);
            }
        }
    }

    public void relayoutSplitTasks(boolean bringFront) {
        synchronized (lock) {
            if (!active || platform.displayId() <= 0) return;
            lastAction = repo.uptime();
            int emptySlot = getEmptySplitSlot();
            if (emptySlot >= 0) {
                syncLauncherForSplit(emptySlot, bringFront);
            } else {
                ensureLauncherTaskFullscreenInBg();
            }
            if (slot0 != null && !slot0.isEmpty()) {
                applySplitSlot(0, task0, slot0, null, bringFront);
            }
            if (slot1 != null && !slot1.isEmpty()) {
                applySplitSlot(1, task1, slot1, null, bringFront);
            }
        }
    }

    private boolean splitAssign(int slot, int tid, String pkg, String cls) {
        return handleSplitAction(slot == 0 ? 1 : 2, tid, pkg, cls);
    }

    public boolean handleSplitAction(int action, int arg, String pkg, String cls) {
        synchronized (lock) {
            if (platform.displayId() <= 0 || !platform.available()) return false;
            lastAction = repo.uptime();
            if (action == 1 || action == 2) {
                int slot = (action == 1) ? 0 : 1;
                if (!repo.allowedCompat(pkg)) return false;
                String safeCls = null;
                if (cls != null && !cls.isEmpty()) {
                    if (!repo.allowedLaunch(pkg, cls)) return false;
                    safeCls = cls;
                } else if (!platform.hasLaunchIntent(pkg)) {
                    return false;
                }
                int safeArg = (arg > 0 && repo.allowedTask(arg, pkg, false)) ? arg : -1;
                active = true;
                if (slot == 0) {
                    slot0 = pkg;
                    task0 = safeArg;
                    if (pkg.equals(slot1)) {
                        slot1 = "";
                        task1 = -1;
                    }
                } else {
                    slot1 = pkg;
                    task1 = safeArg;
                    if (pkg.equals(slot0)) {
                        slot0 = "";
                        task0 = -1;
                    }
                }
                int emptySlot = getEmptySplitSlot();
                if (emptySlot >= 0) {
                    syncLauncherForSplit(emptySlot, true);
                } else {
                    ensureLauncherTaskFullscreenInBg();
                }
                if (slot == 0) {
                    applySplitSlot(0, task0, slot0, safeCls, true);
                    if (slot1 != null && !slot1.isEmpty()) {
                        applySplitSlot(1, task1, slot1, null, true);
                    }
                } else {
                    applySplitSlot(1, task1, slot1, safeCls, true);
                    if (slot0 != null && !slot0.isEmpty()) {
                        applySplitSlot(0, task0, slot0, null, true);
                    }
                }
                repo.notifyHelper();
                return true;
            } else if (action == 3) {
                if (active && arg == 0) {
                    return handleSplitAction(6, 0, null, null);
                }
                ArrayList<String> cands = new ArrayList<>();
                ArrayList<Integer> candTids = new ArrayList<>();
                java.util.List<SplitTaskCandidate> running=platform.candidates(false);
                for(int pass=0;pass<2&&cands.size()<2;pass++){
                    boolean onlyExt=pass==0;
                    for(SplitTaskCandidate t:running){
                        if(onlyExt&&t.displayId!=platform.displayId())continue;
                        String p=t.pkg;
                        if(repo.protectedPackage(p)||!repo.allowedCompat(p))continue;
                        int tid=t.taskId;
                        if(tid>0&&!cands.contains(p)){cands.add(p);candTids.add(tid);if(cands.size()>=2)break;}
                    }
                }
                if(cands.size()<2){
                    for(SplitTaskCandidate t:platform.candidates(true)){
                        String p=t.pkg;
                        if(repo.protectedPackage(p)||!repo.allowedCompat(p))continue;
                        int tid=t.taskId;
                        if(tid>0&&!cands.contains(p)){cands.add(p);candTids.add(tid);if(cands.size()>=2)break;}
                    }
                }
                if (cands.isEmpty()) return false;
                active = true;
                slot0 = cands.get(0);
                task0 = candTids.get(0);
                if (cands.size() >= 2) {
                    slot1 = cands.get(1);
                    task1 = candTids.get(1);
                } else {
                    slot1 = "";
                    task1 = -1;
                }
                relayoutSplitTasks(true);
                repo.notifyHelper();
                return true;
            } else if (action == 4) {
                ratio = repo.clampRatio(arg / 100f);
                if (active) {
                    relayoutSplitTasks(false);
                }
                repo.notifyHelper();
                return true;
            } else if (action == 5) {
                String tmpPkg = slot0;
                int tmpTid = task0;
                slot0 = slot1;
                task0 = task1;
                slot1 = tmpPkg;
                task1 = tmpTid;
                if (active) {
                    relayoutSplitTasks(true);
                }
                repo.notifyHelper();
                return true;
            } else if (action == 6) {
                exitSplitAndRestore(true);
                return true;
            }
            return false;
        }
    }

    private void restoreLeavingSplitTask(String leavingPkg, int leavingTid) {
        if ((leavingPkg == null || leavingPkg.isEmpty()) && leavingTid <= 0) return;
        int tid = leavingTid > 0 ? leavingTid : repo.findTask(leavingPkg);
        if (tid > 0 && repo.mode(leavingPkg) != 3) {
            repo.fullscreen(tid, true);
        }
        if (leavingPkg != null && !leavingPkg.isEmpty()) {
            int cfgMode = repo.mode(leavingPkg);
            if (cfgMode != 1) {
                repo.compat(leavingPkg, cfgMode, false);
            }
        }
    }

    public void detachPkgFromSplit(String pkg, int taskId) {
        synchronized (lock) {
            if (!active) return;
            boolean changed = false;
            String old0Pkg = null, old1Pkg = null;
            int old0Tid = -1, old1Tid = -1;
            if ((taskId > 0 && taskId == task0) || (pkg != null && !pkg.isEmpty() && pkg.equals(slot0))) {
                old0Pkg = slot0;
                old0Tid = task0;
                slot0 = "";
                task0 = -1;
                changed = true;
            }
            if ((taskId > 0 && taskId == task1) || (pkg != null && !pkg.isEmpty() && pkg.equals(slot1))) {
                old1Pkg = slot1;
                old1Tid = task1;
                slot1 = "";
                task1 = -1;
                changed = true;
            }
            if (!changed) return;
            restoreLeavingSplitTask(old0Pkg, old0Tid);
            restoreLeavingSplitTask(old1Pkg, old1Tid);
            boolean has0 = slot0 != null && !slot0.isEmpty();
            boolean has1 = slot1 != null && !slot1.isEmpty();
            if (!has0 && !has1) {
                clearSplitState();
                ensureLauncherTaskFullscreenInBg();
            } else {
                relayoutSplitTasks(true);
            }
            repo.notifyHelper();
        }
    }

    public void exitSplitAndRestore(boolean focusSlot0) {
        synchronized (lock) {
            int t0 = task0 > 0 ? task0 : repo.findTask(slot0);
            int t1 = task1 > 0 ? task1 : repo.findTask(slot1);
            String p0 = slot0;
            String p1 = slot1;
            clearSplitState();
            ensureLauncherTaskFullscreenInBg();
            restoreLeavingSplitTask(p1, t1);
            restoreLeavingSplitTask(p0, t0);
            if (t0 > 0 && repo.mode(p0) != 3 && focusSlot0) {
                repo.switchTask(t0, p0);
            }
            repo.notifyHelper();
        }
    }

    private void applySplitSlot(int slot, int knownTid, String pkg, String cls, boolean launchIfMissing) {
        if (platform.displayId() <= 0 || pkg == null || pkg.isEmpty()) return;
        repo.compat(pkg, 1, false);
        TaskRect bounds = repo.splitBounds(slot, ratio);
        int tid = knownTid > 0 ? knownTid : repo.findTask(pkg);
        if (tid > 0) {
            if (slot == 0) task0 = tid;
            else task1 = tid;
            repo.multiWindow(tid, bounds, launchIfMissing);
            if (launchIfMissing) {
                if (repo.bringFront(tid, bounds)) {
                    repo.multiWindow(tid, bounds, true);
                    repo.post(() -> verifySplitSlotAsync(slot, pkg), 180L);
                    return;
                }
            } else {
                return;
            }
        }

        if (!launchIfMissing || !platform.launch(pkg,cls,bounds,false)) return;
        repo.post(() -> verifySplitSlotAsync(slot, pkg), 220L);
        repo.post(() -> verifySplitSlotAsync(slot, pkg), 600L);
        repo.post(() -> verifySplitSlotAsync(slot, pkg), 1200L);
        repo.post(() -> verifySplitSlotAsync(slot, pkg), 1850L);
    }
}
