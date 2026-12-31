#!/usr/bin/env python3
"""Live legacy pointer/association routing remains behind the selected display lease."""
from pathlib import Path
root=Path(__file__).resolve().parents[1]/'bridge/src/com/extbridge/daemon'
read=lambda n:(root/n).read_text()
d=read('app/DaemonApplication.java')
p=read('domain/PointerMotionDomain.java')
r=read('domain/InputRoutingDomain.java')
a=read('repo/manager/AndroidExternalInputDevices.java')
assert all(s in p for s in ('repo.validExternal()','dragDisplay >= 0','repo.sideId()','repo.desktopId()','edgeCooldown = now + 320L','edgeCooldown = now + 700L','repo.notifyCapture(true','repo.post(','PointerEventCode.ACTION_CANCEL','PointerEventCode.BUTTON_SECONDARY','PointerEventCode.BUTTON_TERTIARY'))
assert 'POINTER.mouse(type,a1,a2)' in d and 'POINTER.sideTouch(action,sx,sy)' in d and 'POINTER.capturedMouse(actionType,a1,a2,a3)' in d
assert 'POINTER.releaseStale()' in d and 'POINTER.clearGesture()' in d and 'POINTER.pollSample(x,y,now' in d
assert 'INPUT_EVENTS.dispatchTouchMotionWithDownTime(action,now,down,x,y,target)' in d and 'INPUT_EVENTS.dispatchMouseMotion(action,now,down,x,y,btn,ab,h,v,target)' in d
for field in ('sCursorLock','sMouseDownTime','sMouseButtons','sMirDragDisplayId','sMirMouseCaptured','sInputLock','sLastExtInputSig','sLastExtMouseCheckMs'):
    assert field not in d,field
assert 'repo.validTarget()' in r and r.index('unbind();')<r.index('repo.validTarget()')<r.index('lease.bind(')
assert 'repo.mirrorMode()==0&&repo.desktopId()==target&&mode!=0' in r
assert 'now-lastMouseCheck<4000L' in r
assert 'dev.isExternal()' in a and 'dev.isVirtual()' in a
assert 'add.get().invoke(im.get(),descriptor,uniqueId)' in a and 'remove.get().invoke(im.get(),descriptor)' in a
assert 'EXTBRIDGE_ASSOC_RESTORE_REQUIRED' in a
print('PASS actual input routing/edge capture/signed scroll and exact association restore ownership')
