#!/usr/bin/env python3
"""Actual selected-display lifecycle and strict CLI assembly; D14 producer generation proof."""
from pathlib import Path
root=Path(__file__).resolve().parents[1]
base=root/'bridge/src/com/extbridge/daemon'
read=lambda n:(base/n).read_text()
app=read('app/DaemonApplication.java');entry=read('SkyBridgeDaemon.java');d=read('domain/ProjectionRuntimeDomain.java')
platform=read('repo/manager/AndroidProjectionAttachmentPlatform.java');sel=read('repo/manager/AndroidSelectedLegacyDisplay.java')
listener=read('repo/manager/AndroidMirrorGeometryListener.java')
assert listener.count('listener==this')==2 and 'postLease.accept(r,0L);postLease.accept(r,120L);' in listener and 'h.post(r)' not in listener
fixture=(root/'tests/presentation-fixture/src/com/sky0458/extbridge/fixture/ProducerActivity.java').read_text()
assert d.index('if(id<=0||repo.resolvedExternalId()!=id)return;')<d.index('repo.prepareDesktopSurface(')<d.index('repo.createDesktop(')
assert d.index('repo.windowPolicy(desktopId')<d.index('if(!applyTransform()||!reassert())')<d.index('repo.syncInput()')
assert 'repo.resolvedExternalId()==extId' in d and 'repo.resolvedExternalId()!=extId' in d
assert 'if(!switching)target=null;' in d and 'repo.cleanup(switching);target=null;' in d
assert 'repo.cleanup(false);repo.notifyHelper();' in d
assert 'Screen target,boolean suspended' in sel and 'matches.test(target.id,target.generation)' in sel and 'matchesLegacy(d,target)?d:null' in sel
assert platform.index('resources.getVd().resize(w,h,dpi)')<platform.index('resources.getVd().setSurface(newSurf)')<platform.index('resources.setBbq(newBbq)')<platform.index('oldSurf.release()')
assert 'LIFECYCLE.attachDesktop(id)' in app and 'LIFECYCLE.attachMirror(id)' in app and 'LIFECYCLE.inputAuthorized(lease)' in app
assert 'com.extbridge.daemon.app.DaemonApplication.main(args);' in entry
# Composition root is not a renaming escape for actual privileged operations.
for forbidden in ('Class.forName(','.getMethod(','.invoke(','new LocalServerSocket','MotionEvent.obtain(','new KeyEvent(','createVirtualDisplay(','setSurface(newSurf)','sMirDragDisplayId','sSplitLock','sAppModes','sPhysW','legacyTarget ='):
    assert forbidden not in app,forbidden
assert 'long token=++generation;clearPreview();waiting(token' in fixture
assert 'actualWidth!=frameWidth||actualHeight!=frameHeight' in fixture
assert 'generation!=token||isDestroyed()' in fixture and 'NEW FRAME g' in fixture
assert 'long rollbackToken=++generation;clearPreview()' in fixture and 'Resize D14 NOT passed' in fixture
assert 'shownGeneration=-1' in fixture and 'preview.setImageDrawable(null)' in fixture
print('PASS actual runtime lease/resource/CLI composition and new-generation D14 producer source predicates')
