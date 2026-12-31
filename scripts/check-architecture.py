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
# Preserve the 26 unmigrated legacy branches exactly and verify the ten moved
# input cases remain covered by the actual post-authentication dispatcher.
baseline=subprocess.check_output(['git','show','ee4eca4b793311d1f41e10fb0c38b0ba3155e369:bridge/src/com/extbridge/daemon/ExtBridge.java'],cwd=ROOT,text=True)
actual=(daemon/'SkyBridgeDaemon.java').read_text()
def branches(s):
    end=s.index('            return super.onTransact(code, data, reply, flags);')
    s=s[:end]
    pattern=r'^(?:            if|            } else if) \(code == (\d+)\) \{'
    found=list(re.finditer(pattern,s,re.M))
    return {int(m[1]):s[m.end():found[i+1].start() if i+1<len(found) else len(s)]
            .replace('MirrorGeom ','MirrorGeometry ').replace('com.extbridge.helper.sky0458','com.extbridge.helper')
            for i,m in enumerate(found)}
old=branches(baseline);new=branches(actual)
moved={10,11,13,14,17,18,19,41,42,43}
assert set(old)==set(range(10,45))|{99}
assert set(new)==set(old)-moved
assert new=={code:body for code,body in old.items() if code not in moved}, "unmigrated legacy wire branch changed"
codec=(daemon/'controller/LegacyInputWireCodec.java').read_text()
observed=set(map(int,re.findall(r'case (\d+):',codec)))
assert observed==moved
# Compare ordered request reads and reply writes for all transferred cases.
def shape(s):
    return re.findall(r'\b(data\.read(?:Int|Float|String)|reply\.writeInt)\(',s)
case_parts=re.split(r'case (\d+):',codec)
for i in range(1,len(case_parts),2):
    code=int(case_parts[i]);assert shape(case_parts[i+1])==shape(old[code]), f'input v1 field shape changed: {code}'
auth=actual.index('if (!isTrustedCaller(Binder.getCallingUid()))')
enforce=actual.index('data.enforceInterface(BINDER_DESC);',actual.index('if (code >= 10 && code <= 99)',auth))
dispatch=actual.index('legacyInputWire.handles(code)',enforce)
assert auth<enforce<dispatch
print("PASS 26 unchanged daemon v1 transaction bodies + 10 migrated input wire shapes and trusted dispatch")
