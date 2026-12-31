#!/usr/bin/env python3
"""Source guard: actual WCT/snapshot adapters, split routes and original task authority."""
from pathlib import Path
import re
root=Path(__file__).resolve().parents[1]/'bridge/src/com/extbridge/daemon'
read=lambda f:(root/f).read_text()
w=read('repo/manager/AndroidTaskWindowRepository.java')
d=read('domain/TaskWindowDomain.java')
snap=read('repo/manager/AndroidTaskSnapshotRepository.java')
split=read('domain/SplitDesktopDomain.java')
platform=read('repo/manager/AndroidSplitPlatformRepository.java')
daemon=read('app/DaemonApplication.java')
assert all(x in w for x in ('getAllRootTaskInfosOnDisplay','getAllRootTaskInfos','getWindowOrganizerController','android.window.WindowContainerTransaction','setAlwaysOnTop','setWindowingMode','setBounds','applyTransaction','resizeTask','setTaskResizeable','moveRootTaskToDisplay','"cmd", "activity", "task", "resize"'))
assert all(x in snap for x in ('getTaskSnapshotManager','takeTaskSnapshot','getTaskSnapshot','tid, 0L, 3','tid, true, true, false'))
assert snap.index('Object mgr = getTaskSnapshotManager()')<snap.index('return invokeSnapshotOnTarget(atm.get(), tid, live)')
multi=d[d.index("public void multiWindow"):]
assert multi.index('repo.moveToDisplay(id)')<multi.index('repo.enableResizeable(id)')<multi.index('if(repo.windowingMode(id)==5)')<multi.index('transition(id,6,null)')
assert 'if(l>=2)l-=2;else if(right-l>64)right-=2;else b=Math.max(t+64,b-2)' in d
assert 'repo.allowedTask(arg, pkg, false)' in split and 'repo.allowedLaunch(pkg, cls)' in split
assert split.index('restoreLeavingSplitTask(p1, t1)')<split.index('restoreLeavingSplitTask(p0, t0)')
for delay in ('180L','220L','600L','1200L','1850L'):assert delay in split
assert all(x in platform for x in ('FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED','setLaunchDisplayId(displayId())','setLaunchWindowingMode','intent.putExtra("extId",displayId())'))
task=read('domain/TaskActionDomain.java')
assert 'repo.routeLaunch(pkg,cls,launcher)' in task and 'repo.routeSwitch(safeTid,safePkg)' in task
assert 'TASK_ACTIONS.launch(pkg,cls)' in daemon and 'TASK_ACTIONS.switchTask(id,pkg)' in daemon
assert 'SPLIT.state()' in daemon and 'sSplitLock' not in daemon and 'sTaskSnapshotMgr' not in daemon
print('PASS actual task WCT/ATM/snapshot adapter signatures, two-pixel sync and split authority/delays/restore routes')
