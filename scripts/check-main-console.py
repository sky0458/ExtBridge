#!/usr/bin/env python3
"""Legacy pairing-notification Android body kept exact; Main consumes real typed services."""
from pathlib import Path
import subprocess,re
ROOT=Path(__file__).resolve().parents[1]
base='ee4eca4b793311d1f41e10fb0c38b0ba3155e369'
old=subprocess.check_output(['git','show',base+':helper/src/com/extbridge/helper/AdbBootstrap.java'],cwd=ROOT,text=True)
root=ROOT/'helper/src/com/extbridge/helper/sky0458'
adapter=(root/'repo/manager/activation/AndroidActivationUiRepository.java').read_text()
entry=(root/'controller/MainEntry.kt').read_text()
def body(s,start):
    a=s.index('        NotificationManager nm =',s.index(start));b=s.index('\n    }',a)+6
    return s[a:b]
expected=body(old,'public static void showPairingNotification')
expected=expected.replace('new Intent(ctx, AdbPairingReceiver.class)','new Intent().setClassName(ctx,ManifestComponents.PAIR_RECEIVER)').replace('new Intent(ctx, MainActivity.class)','new Intent().setClassName(ctx,ManifestComponents.MAIN_ACTIVITY)')
expected=expected.replace('KEY_PAIR_INPUT','ActivationNotificationProtocol.KEY_PAIR_INPUT').replace('ACTION_PAIR_REPLY','ActivationNotificationProtocol.ACTION_PAIR_REPLY').replace('        DiscoveryState ds = getDiscoveryState();\n','')
assert expected==body(adapter,'public void show(')
assert 'activation.showPairingNotification' in entry and 'client.applyConfigDetailed' in entry and 'deps.monitor.recommend' in entry
assert 'deps.rules.list' in entry and 'widgets.allocate' in entry and 'widgetPending.take()' in entry and 'onboarding.requestNotifPopup' in entry
assert 'BridgeClient.' not in entry and 'BridgeService.' not in entry and 'AdbBootstrap.' not in entry and 'ShizukuBootstrap.' not in entry
assert (root/'controller/ui/MainUiDependencies.java').exists()
print('PASS exact original pairing Notification/RemoteInput/PendingIntent body and typed Main entrypoint routes')
