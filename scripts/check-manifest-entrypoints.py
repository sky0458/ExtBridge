#!/usr/bin/env python3
"""Check identities and trust declarations separately from the layer inventory."""
from pathlib import Path
import re, xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1]
NS='{http://schemas.android.com/apk/res/android}'
manifest=ROOT/'helper/AndroidManifest.xml'
app=ET.parse(manifest).getroot().find('application')
namespace=re.search(r'(?m)^\s*namespace\s*=\s*"([\w.]+)"',(ROOT/'helper/build.gradle.kts').read_text())[1]
def qual(name):return namespace+name if name.startswith('.') else name if '.' in name else namespace+'.'+name
entries={qual(e.get(NS+'name')):e for e in [app,*list(app)] if e.get(NS+'name') and e.tag in ('application','activity','service','receiver','provider')}
assert len(entries)==14, list(entries)
for fqcn,e in entries.items():
    if fqcn.startswith(namespace+'.'):
        path=ROOT/'helper/src'/Path(*fqcn.split('$')[0].split('.'))
        assert any(path.with_suffix(s).is_file() for s in ('.java','.kt')),fqcn
        if '$' in fqcn:
            assert re.search(r'\bclass\s+'+re.escape(fqcn.split('$')[1])+r'\b',path.with_suffix('.java').read_text()),fqcn
    else:assert fqcn=='rikka.shizuku.ShizukuProvider'
    print('MANIFEST ENTRY',fqcn,e.tag,'exported='+str(e.get(NS+'exported')),'permission='+str(e.get(NS+'permission')))
def actual(name):return entries[namespace+'.'+name]
assert actual('ControlReceiver').get(NS+'permission')=='android.permission.INJECT_EVENTS'
assert actual('ControlReceiver').get(NS+'exported')=='true'
assert actual('ControlReceiver$Internal').get(NS+'exported')=='false'
assert actual('AdbPairingReceiver').get(NS+'exported')=='false'
assert actual('NavAssistService').get(NS+'permission')=='android.permission.BIND_ACCESSIBILITY_SERVICE'
assert actual('BridgeProvider').get(NS+'authorities')==namespace+'.provider'
assert actual('BridgeProvider').get(NS+'exported')=='true'
assert entries['rikka.shizuku.ShizukuProvider'].get(NS+'permission')=='android.permission.INTERACT_ACROSS_USERS_FULL'
assert app.get(NS+'name')=='.app.HelperApplication'
# Exact expected fork manifest identity and all declared permission names, independent of local Git aliases.
expected={'android.permission.SYSTEM_ALERT_WINDOW','android.permission.POST_NOTIFICATIONS','android.permission.FOREGROUND_SERVICE',
'android.permission.FOREGROUND_SERVICE_SPECIAL_USE','android.permission.ACCESS_WIFI_STATE','android.permission.ACCESS_NETWORK_STATE',
'android.permission.CHANGE_WIFI_MULTICAST_STATE','android.permission.INTERNET','android.permission.BLUETOOTH'}
assert {x.get(NS+'name') for x in ET.parse(manifest).getroot().findall('uses-permission')}==expected
protocol=ROOT/'helper/src'/Path(*namespace.split('.'))/'protocol/ManifestComponents.java'
for name,value in re.findall(r'public static final String (\w+)\s*=\s*"([\w.$]+)"',protocol.read_text()):
    assert value in entries,(name,value)
print('PASS stable manifest entry identities and trust declarations; compiled entrypoints checked separately')
