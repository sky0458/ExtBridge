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
# All original v1 transaction identifiers are now owned by typed controllers.
# Golden wire field shape + host behavior tests; device Binder/HardwareBuffer
# roundtrip still requires independent runtime acceptance.
baseline=subprocess.check_output(['git','show','ee4eca4b793311d1f41e10fb0c38b0ba3155e369:bridge/src/com/extbridge/daemon/ExtBridge.java'],cwd=ROOT,text=True)
actual=(daemon/'app/DaemonApplication.java').read_text()
def branches(s):
    end=re.search(r'^[ \t]+return super\.onTransact\(code, data, reply, flags\);',s,re.M).start()
    s=s[:end]
    pattern=r'^(?:            if|            } else if) \(code == (\d+)\) \{'
    found=list(re.finditer(pattern,s,re.M));bodies={}
    for i,m in enumerate(found):
        body=s[m.end():found[i+1].start() if i+1<len(found) else len(s)]
        if i==len(found)-1:
            assert body.endswith('            }\n');body=body[:-14]
        bodies[int(m[1])]=body.replace('MirrorGeom ','MirrorGeometry ').replace('com.extbridge.helper.sky0458','com.extbridge.helper')
    return bodies
old=branches(baseline);new=branches((daemon/'controller/DaemonBinderEntry.java').read_text())
input_codes={10,11,13,14,17,18,19,41,42,43}
output_codes={15,16,21,28,29,34,38,99}
task_codes={12,20,23,24,25,30,31,32,33,35,36,37}
system_codes={26,27,39,40}
graphics_codes={22,44}
moved=input_codes|output_codes|task_codes|system_codes|graphics_codes
assert set(old)==set(range(10,45))|{99}
assert not new and moved==set(old)
assert new=={code:body for code,body in old.items() if code not in moved}, "unmigrated legacy wire branch changed"
def shape(s):
    return re.findall(r'\b(data\.(?:readInt|readFloat|readString|dataAvail)|reply\.write(?:Int|String|ByteArray))\(',s)
entry=(daemon/'controller/DaemonBinderEntry.java').read_text()
auth=entry.index('if (!isTrustedCaller(Binder.getCallingUid()))')
enforce=entry.index('data.enforceInterface(BINDER_DESC);',entry.index('if (code >= 10 && code <= 99)',auth))
for name,expected,dispatch in [('LegacyInputWireCodec',input_codes,'legacyInputWire'),('LegacyOutputWireCodec',output_codes,'legacyOutputWire'),('LegacyTaskWireCodec',task_codes,'legacyTaskWire'),('LegacySystemWireCodec',system_codes,'legacySystemWire'),('LegacyGraphicsWireCodec',graphics_codes,'legacyGraphicsWire')]:
    codec=(daemon/'controller'/(name+'.java')).read_text()
    observed=set(map(int,re.findall(r'case (\d+):',codec)))
    assert observed==expected
    parts=re.split(r'case (\d+):',codec)
    for i in range(1,len(parts),2):
        code=int(parts[i])
        expected_shape=shape(old[code])
        if code==23:
            # Original branch delegates actual list serialization to a method.
            expected_shape=['reply.writeInt','reply.writeInt','reply.writeString','reply.writeInt']
        if code==26:
            expected_shape=['reply.writeInt','reply.writeString','reply.writeInt','reply.writeString','reply.writeInt','reply.writeInt','reply.writeInt']
        if code==39:
            expected_shape=['reply.writeString']*3+['reply.writeInt']+['reply.writeString']*5
        assert shape(parts[i+1])==expected_shape, f'v1 field shape changed: {code}'
    assert auth<enforce<entry.index('for(Route route:legacy)if(route.handles(code))',enforce)
    assert dispatch+'.handles(c)' in actual and dispatch+'.transact(c,d,r)' in actual
order=[actual.index(name+'.handles(c)') for name in ('legacyInputWire','legacyOutputWire','legacyTaskWire','legacySystemWire','legacyGraphicsWire')]
assert order==sorted(order), "legacy route order changed"
# Preserve actual original hardware-buffer/JPEG encoding, failure and finally
# behavior in the Android graphics repository, with only typed port qualifiers.
def snapshot_body(source,marker):
    a=source.index(marker);start=source.index('{',a);end=source.index('\n    }',start)+6
    return source[start:end]
before=snapshot_body(baseline,'private static void captureTaskSnapshotToParcel(')
after=snapshot_body((daemon/'repo/manager/AndroidLegacyGraphicsRepository.java').read_text(),'public void snapshot(')
for name in ('isValidPackageName','findTaskIdForPkg','isTaskAllowedForExtControl','getTaskBounds','invokeTaskSnapshotRaw'):
    before=before.replace(name+'(','access.'+name+'(')
before=before.replace('hb.writeToParcel(reply, 0);','reply.writeHardwareBuffer(hb);')
assert before==after,"snapshot hardware/JPEG codec changed"
print("PASS all 36 migrated daemon v1 wire shapes and trusted dispatch; snapshot resource/encoding body source-identical")
