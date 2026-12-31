#!/usr/bin/env python3
"""Original system/radio/media adapter wire and restore ordering source evidence."""
from pathlib import Path
import re,subprocess
ROOT=Path(__file__).resolve().parents[1]
BASE='ee4eca4b793311d1f41e10fb0c38b0ba3155e369'
old=subprocess.check_output(['git','show',BASE+':bridge/src/com/extbridge/daemon/ExtBridge.java'],cwd=ROOT,text=True)
root=ROOT/'bridge/src/com/extbridge/daemon'
read=lambda name:(root/name).read_text()
daemon=read('app/DaemonApplication.java')
system=read('domain/SystemRuntimeDomain.java')
adapter=read('repo/manager/AndroidSystemRuntimeRepository.java')
tele=read('domain/MirrorTelemetryDomain.java')
tele_adapter=read('repo/manager/AndroidMirrorTelemetryRepository.java')
dim=read('domain/ScreenDimDomain.java')
dim_adapter=read('repo/manager/AndroidScreenBrightnessRepository.java')
actions=re.findall(r'case Settings\.ACTION_(\w+):',old[old.index('private static boolean isAllowedSettingsAction'):old.index('private static boolean execSysAction')])
expected={'android.settings.'+a for a in actions if a!='MANAGE_OVERLAY_PERMISSION'}|{'android.settings.action.MANAGE_OVERLAY_PERMISSION'}
assert set(re.findall(r'case "([^"]+)":',system))==expected
for literal in ('getService",String.class','setBindAppWidgetPermission','hasBindAppWidgetPermission','"com.extbridge.helper.sky0458", 0, true','"com.extbridge.helper.sky0458", 0)'):
    assert literal.replace(' ','') in adapter.replace(' ','') or literal in adapter,literal
assert 'repo.verifiedHelperUid()>0&&repo.grantWidget()' in system
assert 'now - lastCheck < 2500L' in system and 'now-lastRefresh>=1800L' in tele
for literal in ('"cmd", "wifi", "status"','"dumpsys", "bluetooth_manager"'):
    assert literal in old and literal in system
for literal in ('"dumpsys","media_session"','dumpsys audio 2>/dev/null | grep -A 8','content://com.android.calendar/instances/when/','"title","begin","allDay"','"begin ASC"'):
    assert literal in tele_adapter,literal
assert 'entry.begin<nowEpoch-3600_000L&&entry.allDay==0' in tele
assert '48L*3600L*1000L' in tele and 'return ++shown[0]<2' in tele
assert dim.index('platform.selectedExternalAccepted()')<dim.index('journal.save(saved)')<dim.index('platform.applyDim')<dim.index('platform.readCurrentSetting()')
assert dim.index('BrightnessDomain.externalVisibleChange')<dim.index('platform.restore(')
assert 'if(verifyInt>1)journal.clearAfterVisible(verifyInt)' in dim
assert 'getBrightnessInfo' in dim_adapter and 'getDisplay(0)' in dim_adapter and 'screen_brightness_mode 0; ' in dim_adapter
assert '()->!DaemonApplication.LIFECYCLE.suspended()&&DaemonApplication.LIFECYCLE.accepted()&&DaemonApplication.LIFECYCLE.extId()>0&&findExternalDisplay()!=null' in daemon
assert 'SCREEN_DIM.restorePending()' in daemon and 'SCREEN_DIM.restoreOrphan()' in daemon
assert 'SYSTEM_RUNTIME.status()' in daemon and 'MIRROR_TELEMETRY.status()' in daemon
assert 'sLastSysCheckMs' not in daemon and 'sScreenDimLock' not in daemon and 'sCachedAudioRoute' not in daemon
print('PASS original system allowlist/verified widget/telemetry cadence, brightness selected target and journal ordering, live typed daemon routes')
