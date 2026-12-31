#!/usr/bin/env python3
"""Actual mirror sidebar view ownership, not an unused rendering copy."""
from pathlib import Path
import re,subprocess
ROOT=Path(__file__).resolve().parents[1]
base='ee4eca4b793311d1f41e10fb0c38b0ba3155e369'
old=subprocess.check_output(['git','show',base+':helper/src/com/extbridge/helper/BridgeService.java'],cwd=ROOT,text=True)
root=ROOT/'helper/src/com/extbridge/helper/sky0458'
overlay=root/'controller/BridgeOverlayEntry.java'
if not overlay.is_file():overlay=root/'BridgeService.java'
actual=overlay.read_text()
owner=(root/'controller/components/MirrorSidebarViews.java').read_text()
def body(s,name):
    m=re.search(r'^    (?:private|public) (?:static )?[\w<>]+ '+name+r'\([^\n]*\) \{',s,re.M)
    assert m,name;a=s.index('{',m.start());b=s.index('\n    }',a)+6;return s[a:b]
for name in ('makeMirrorCard','makeMirPillBtn','setMirPillBg','makeMirLabel','buildMirClockCard','buildMirBattCard','buildMirWifiCard','buildMirBtCard','formatSpeedRate','formatCountdown'):
    expected=body(old,name).replace('mSideTheme','host.theme()').replace('mBattPct','host.battPct()').replace('mBattCharging','host.battCharging()').replace('mLastSys','host.sys()').replace('mLastMirTel','host.telemetry()')
    assert expected==body(owner,name),name
owned=re.findall(r'^    private \w+ (mMir\w+);',owner,re.M)
assert len(owned)==33,len(owned)
for field in owned:assert not re.search(r'^    private \w+ '+field+r';',actual,re.M),field
for name in ('buildMirrorUnifiedSidebar','buildMirrorDualWing','refreshMirrorSideViews','resetMirrorSideChildRefs'):
    assert re.search(r'sidebar\.'+name+r'\(',actual),name
print('PASS ten original mirror card/format bodies, 33 live view refs singly owned, and actual sidebar lifecycle calls')
