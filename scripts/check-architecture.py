#!/usr/bin/env python3
"""Gate the migrated vertical slice. Existing legacy code is explicitly tracked in the handoff."""
from pathlib import Path
import re, subprocess

ROOT=Path(__file__).resolve().parents[1]
common=ROOT/'common/src/com/extbridge/common'
helper=ROOT/'helper/src/com/extbridge/helper/sky0458'
daemon=ROOT/'bridge/src/com/extbridge/daemon'
# Types in model/protocol are inert values. Repo uses model and repo contracts only.
ALLOWED={
 'model':{'model','protocol'},'protocol':{'model','protocol'},
 'controller':{'controller','service','model','protocol'},
 'service':{'service','domain','model','protocol'},
 'domain':{'domain','repo','model','protocol'},
 'repo':{'repo','model','protocol'}
}
def verify(layer,source):
    for line in re.findall(r'^\s*import\s+(?:static\s+)?([^;]+);',source,re.M):
        if layer in ('service','domain','model','protocol') and (line.startswith('android.') or line.startswith('androidx.')):
            raise AssertionError(f'{layer} has Android import {line}')
        match=re.match(r'com\.extbridge\.(?:common|helper\.sky0458|daemon)\.([a-zA-Z0-9_]+)\.',line)
        if match:
            target=match[1]
            if target not in ALLOWED[layer]:
                raise AssertionError(f'{layer} -> {target}: {line}')
    # This checks imports in new packages, without claiming legacy adapters were rewritten.
    return True
files=[]
for root in (common,helper,daemon):
    for layer in ALLOWED:
        folder=root/layer
        if folder.exists():
            for p in folder.rglob('*.java'):
                verify(layer,p.read_text());files.append(p)
# Negative fixtures should fail: no package-wide allowlist.
for layer, bad in [
    ('controller','import com.extbridge.common.repo.ScreenRepository;'),
    ('service','import com.extbridge.helper.sky0458.repo.DisplayControlRepository;'),
    ('domain','import android.view.Display;'),
    ('repo','import com.extbridge.common.service.DisplaySessionService;'),
]:
    try: verify(layer,bad)
    except AssertionError: pass
    else: raise AssertionError("negative architecture fixture escaped "+layer)
print(f"PASS migrated architecture imports {len(files)} files + 4 negative fixtures")
# The historical 36 v1 transactions must be accounted for. The remaining
# 18 raw branches stay source-identical; moved cases have separate golden wire
# shapes and host behavior tests against the real service and a fake repo.
baseline=subprocess.check_output(['git','show','ee4eca4b793311d1f41e10fb0c38b0ba3155e369:bridge/src/com/extbridge/daemon/ExtBridge.java'],cwd=ROOT,text=True)
actual=(daemon/'SkyBridgeDaemon.java').read_text()
def branches(s):
    end=s.index('            return super.onTransact(code, data, reply, flags);')
    s=s[:end]
    pattern=r'^(?:            if|            } else if) \(code == (\d+)\) \{'
    found=list(re.finditer(pattern,s,re.M));bodies={}
    for i,m in enumerate(found):
        body=s[m.end():found[i+1].start() if i+1<len(found) else len(s)]
        if i==len(found)-1:
            assert body.endswith('            }\n');body=body[:-14]
        bodies[int(m[1])]=body.replace('MirrorGeom ','MirrorGeometry ').replace('com.extbridge.helper.sky0458','com.extbridge.helper')
    return bodies
old=branches(baseline);new=branches(actual)
input_codes={10,11,13,14,17,18,19,41,42,43}
output_codes={15,16,21,28,29,34,38,99}
moved=input_codes|output_codes
assert set(old)==set(range(10,45))|{99}
assert set(new)==set(old)-moved
assert new=={code:body for code,body in old.items() if code not in moved}, "unmigrated legacy wire branch changed"
def shape(s):
    return re.findall(r'\b(data\.(?:readInt|readFloat|readString|dataAvail)|reply\.write(?:Int|String))\(',s)
auth=actual.index('if (!isTrustedCaller(Binder.getCallingUid()))')
enforce=actual.index('data.enforceInterface(BINDER_DESC);',actual.index('if (code >= 10 && code <= 99)',auth))
for name,expected,dispatch in [('LegacyInputWireCodec',input_codes,'legacyInputWire'),('LegacyOutputWireCodec',output_codes,'legacyOutputWire')]:
    codec=(daemon/'controller'/(name+'.java')).read_text()
    observed=set(map(int,re.findall(r'case (\d+):',codec)))
    assert observed==expected
    parts=re.split(r'case (\d+):',codec)
    for i in range(1,len(parts),2):
        code=int(parts[i]);assert shape(parts[i+1])==shape(old[code]), f'v1 field shape changed: {code}'
    assert auth<enforce<actual.index(dispatch+'.handles(code)',enforce)
print("PASS 18 unchanged daemon v1 transaction bodies + 18 migrated input/output wire shapes and trusted dispatch")
