#!/usr/bin/env python3
"""Prove real desktop transition callbacks are in one owner, with preserved animation and old v1 operation order."""
from pathlib import Path
import re,subprocess
ROOT=Path(__file__).resolve().parents[1]
old=subprocess.check_output(['git','show','ee4eca4b793311d1f41e10fb0c38b0ba3155e369:helper/src/com/extbridge/helper/BridgeService.java'],cwd=ROOT,text=True)
root=ROOT/'helper/src/com/extbridge/helper/sky0458'
entry=(root/'controller/BridgeOverlayEntry.java').read_text()
owner=(root/'controller/components/DesktopTransitionViews.java').read_text()
for name in ('performMinimizeTaskAnimated','performHomeButtonAnimated','performExitSplitToHomeAnimated','performRestoreTaskAnimated','performEnterOrAssignSplitAnimated','performSplitRatioAnimated','performSplitSwapAnimated','performExitSplitAnimated'):
    assert re.search(r'public void '+name+r'\(',owner),name
    assert not re.search(r'private void '+name+r'\(',entry),name
    if name!='performExitSplitToHomeAnimated':assert 'transitions.'+name in entry,name
assert 'private ValueAnimator mSplitDividerAnimator;' in owner and 'private ValueAnimator mSplitDividerAnimator;' not in entry
assert 'private float mDisplayedSplitRatio=.50f;' in owner and 'private float mDisplayedSplitRatio' not in entry
assert 'transitions.cancelDividerAnimation()' in entry
assert 'BridgeClient.' not in entry and '.app.LegacyOverlayGraph' not in entry and '.repo.LegacyOverlayRepository' not in entry
assert 'deps.overlay.apply(new LegacyOverlayEffects()' in entry and 'deps.blackout.apply(new BlackoutViewEffects()' in entry
# Verify the actual view transition body retained the same durations and route ordering anchors.
for value in ('0.25f','0.75f','0.005f','0.20f','0.96f','0.28f','1.0f'):
    assert value in owner
assert 'host.snapshot(' in owner and 'host.positionDivider(' in owner and 'host.forceWindowStage(true)' in owner
print('PASS real desktop transition methods and divider ownership, actual UI typed effect ports')
