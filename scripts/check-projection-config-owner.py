#!/usr/bin/env python3
"""Actual physical mode platform probes and v1 mode/config result/lease routes."""
from pathlib import Path
root=Path(__file__).resolve().parents[1]/'bridge/src/com/extbridge/daemon'
read=lambda n:(root/n).read_text()
d=read('app/DaemonApplication.java')
c=read('domain/ProjectionConfigDomain.java')
p=read('repo/manager/AndroidDisplayModeControls.java')
assert c.index('explicit=true;save();')<c.index('if(repo.selectedId()>=0)')<c.index('chosen.request()')<c.index('repo.resizeOrRebuild();return true;')
assert 'if(repo.mirrorMode()==1&&size)' in c and 'if(size)repo.transform()' in c
assert 'lastResult=matched?1:-3' in c and 'lastResult=-2' in c and 'lastResult=-1' in c
assert 'NativeModeDomain.chooseIndex(facts)' in c and 'best.fps()>=49.5f' in c
assert 'repo.post(this::syncPhysical,250)' in c and 'repo.post(this::syncPhysical,700)' in c
assert p.index('EXTBRIDGE_PHYS_API=DisplayManager(3)')<p.index('EXTBRIDGE_PHYS_API=DisplayManager(2)')<p.index('EXTBRIDGE_PHYS_API=DisplayManagerGlobal(2)')<p.index('EXTBRIDGE_PHYS_API=DisplayManagerGlobal(3)')<p.index('EXTBRIDGE_PHYS_API=IDisplayManager(2)')<p.index('EXTBRIDGE_PHYS_API=IDisplayManager(3)')
assert 'set-user-preferred-display-mode' in p and 'requestMode(did,observed)' in p
assert 'CONFIG.prepareDesktop()' in d and 'CONFIG.observeCurrent()' in d and 'CONFIG.apply(w,h,dpi,fps,mode,rot)' in d
assert 'sMSetUserPreferredMode' not in d and 'sHasUserConf' not in d
print('PASS physical mode platform fallback order, observed-only results, persisted config and live lease routes')
