#!/usr/bin/env python3
"""Golden capture thresholds and FIFO user exit route anchored in original touchpad."""
from pathlib import Path
import subprocess,re
ROOT=Path(__file__).resolve().parents[1]
old=subprocess.check_output(['git','show','ee4eca4b793311d1f41e10fb0c38b0ba3155e369:helper/src/com/extbridge/helper/TouchpadActivity.kt'],cwd=ROOT,text=True)
root=ROOT/'helper/src/com/extbridge/helper/sky0458'
gesture=(root/'domain/TouchpadGestureDomain.java').read_text()
entry=(root/'controller/TouchpadEntry.kt').read_text()
queue=(root/'service/TouchpadInputSession.java').read_text()
for n in ('240L','270L','360L','320f','0.045f'):
    expected=n if n!='0.045f' else '.045f'
    assert n in old and expected in gesture,n
assert 'SPEEDS = floatArrayOf(1.0f, 1.6f, 2.3f, 3.2f)' in old and 'SPEEDS = floatArrayOf(1.0f, 1.6f, 2.3f, 3.2f)' in entry
assert '35L' in old and '35L' in entry
assert entry.index('releaseHeldMouseIfNeeded()\n        tpDestroyed = true')>=0
assert 'domain.mouse(4,0f,0f)' in queue and 'io.execute' in queue
print('PASS legacy touchpad gesture thresholds, gain settings, IME delay and FIFO held-release route')
