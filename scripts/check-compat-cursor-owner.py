#!/usr/bin/env python3
"""Original actual cursor/WM compatibility adapter and app rule effect ownership."""
from pathlib import Path
root=Path(__file__).resolve().parents[1]/'bridge/src/com/extbridge/daemon'
read=lambda n:(root/n).read_text()
d=read('app/DaemonApplication.java')
a=read('domain/AppCompatDomain.java')
w=read('repo/manager/AndroidDisplayWindowPolicy.java')
c=read('repo/manager/AndroidMirrorCursorRenderer.java')
p=read('repo/manager/AndroidMirrorCursorPoller.java')
assert 'rules.size()<512||rules.containsKey(pkg)' in a
assert a.index('repo.prepare(pkg)')<a.index('if(applied)save()')<a.index('repo.shell("am","force-stop",pkg)')<a.index('applyAppModeCompat(pkg,mode,true)')<a.index('launch.relaunch')
assert 'healStrayCompatOverrides(true);repo.notifyHelper()' in a
assert 'load(){' in a and 'sAppModes' not in d and 'sCompatOverriddenModes' not in d
for method in ('setShouldShowSystemDecors','setIgnoreOrientationRequest','freezeDisplayRotation','thawDisplayRotation','setDisplayWindowingMode','setDisplayImePolicy','setShouldShowIme'):
    assert method in w
assert 'settings","put","global"' not in w.replace(' ','') or 'restoreGlobalFullscreenPrefs();' in w
assert 'prepareMirrorCursor(scCls,bCls)' in c and 'surf.lockCanvas(null)' in c and 'surf.unlockCanvasAndPost(c)' in c
assert 'task!=this' in p and 'task=null' in p and 'h.removeCallbacks(r)' in p and 'now-lastSizeCheck>=240L' in p
assert 'CURSOR_RENDERER.render(x,y,pressing,show)' in d and 'CURSOR_POLLER.start()' in d and 'CURSOR_POLLER.stop()' in d
assert 'APP_COMPAT.set(pkg,mode,restart)' in d and 'APP_COMPAT.resetAll()' in d
print('PASS cursor renderer/poller ownership and actual app compat/WM/IME routes')
