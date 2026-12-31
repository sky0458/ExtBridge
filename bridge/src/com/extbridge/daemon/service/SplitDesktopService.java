package com.extbridge.daemon.service;
import com.extbridge.daemon.domain.SplitDesktopDomain;
import com.extbridge.daemon.model.SplitDesktopState;
public final class SplitDesktopService {
    private final SplitDesktopDomain d;
    public SplitDesktopService(SplitDesktopDomain d){this.d=d;}
    public boolean active(){return d.active();}
    public long lastAction(){return d.lastAction();}
    public SplitDesktopState state(){return d.state();}
    public boolean halfPicker(){return d.halfPicker();}
    public boolean action(int a,int arg,String pkg,String cls){return d.handleSplitAction(a,arg,pkg,cls);}
    public int routeLaunch(String pkg,String cls,boolean launcher){return d.routeLaunch(pkg,cls,launcher);}
    public boolean routeSwitch(int id,String pkg){return d.routeSwitch(id,pkg);}
    public void exitIfActive(){d.exitIfActive();}
    public void clear(){d.clearSplitState();}
    public void exit(boolean focus){d.exitSplitAndRestore(focus);}
    public void detach(String pkg,int id){d.detachPkgFromSplit(pkg,id);}
    public void relayout(boolean front){d.relayoutSplitTasks(front);}
    public void fullscreenLauncher(){d.ensureLauncherTaskFullscreenInBg();}
    public int launcherTask(){return d.findLauncher();}
}
