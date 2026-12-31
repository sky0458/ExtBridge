#!/usr/bin/env python3
"""Original Canvas draw/restore body and Activity frame timings remain unchanged."""
from pathlib import Path
import subprocess,re
ROOT=Path(__file__).resolve().parents[1]
base='ee4eca4b793311d1f41e10fb0c38b0ba3155e369'
old=subprocess.check_output(['git','show',base+':helper/src/com/extbridge/helper/BridgeService.java'],cwd=ROOT,text=True)
act=subprocess.check_output(['git','show',base+':helper/src/com/extbridge/helper/SideControlActivity.java'],cwd=ROOT,text=True)
root=ROOT/'helper/src/com/extbridge/helper/sky0458'
renderer=(root/'controller/components/MirrorWingRenderer.java').read_text()
entry=(root/'controller/SideControlEntry.java').read_text()
def draw_body(text):
    a=text.index('        int save = canvas.save();',text.index('renderMirrorWingToCanvas') if 'renderMirrorWingToCanvas' in text else 0)
    b=text.index('\n    }',a)+6;return text[a:b]
assert draw_body(old)==draw_body(renderer)
assert re.findall(r'mHandler.postDelayed\([^\n]+?\)',act)==re.findall(r'mHandler.postDelayed\([^\n]+?\)',entry)
assert 'service.mapTouch' in entry and 'service.fit' in entry
print('PASS exact mirror-wing Android Canvas save/scale/draw/restore and Activity frame timing')
