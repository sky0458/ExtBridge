#!/usr/bin/env python3
from pathlib import Path
root=Path(__file__).resolve().parents[1]/'bridge/src/com/extbridge/daemon'
read=lambda n:(root/n).read_text()
d=read('app/DaemonApplication.java');t=read('domain/TaskActionDomain.java');p=read('repo/manager/AndroidTaskActionPlatform.java')
key=read('domain/KeyboardDomain.java');events=read('repo/manager/AndroidKeyboardEvents.java')
assert t.index('if(!repo.allowedLaunch(pkg,cls))return false;')<t.index('repo.routeLaunch(pkg,cls,launcher)')<t.index('platform.launchComponent')
assert 'if(!repo.allowedTask(taskId,null,true))return false;' in t and 'if(want)return -2;' in t
assert 'side!=repo.sideId()||repo.suspended()||repo.mirrorMode()!=1' in t
assert 'if(repo.suspended()||repo.externalId()<=0)return;' in t
assert 'LIFECYCLE.canRunLease(gen)' in d
assert 'repo.postLease(()->{if(repo.mirrorMode()==0&&repo.desktopId()==target&&repo.inputMode()!=0)repo.focus(target);},120L)' in t
assert 'public void postLease(Runnable r,long delay){postForLease(r,delay);}' in d and 'postFocus(' not in d and 'postFocus(' not in t
assert 'long lease=DaemonApplication.LIFECYCLE.generation();' in d and 'LIFECYCLE.canRunLease(lease)' in d
assert 'setLaunchWindowingMode", int.class).invoke(opts, 1)' in p and 'moveRootTaskToDisplay' in p
assert 'TASK_ACTIONS.launch(pkg,cls)' in d and 'TASK_ACTIONS.sanitize(startup)' in d
assert 'KEYBOARD.key(keyCode,metaState)' in d and 'KEYBOARD.ascii(text)' in d
assert 'if(!outcome.accepted&&outcome.stamped&&code==BACK&&meta==0)' in key
assert 'if(target>0&&!down.stamped)return down' in events and 'if(target>0&&!result.stamped)return' in events
print('PASS live task action and keyboard target-stamp refusal routes, generation-fenced selected Home cleanup')
