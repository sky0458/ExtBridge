#!/usr/bin/env python3
"""Trusted broadcast action/extra/async boundary remains explicit after extraction."""
from pathlib import Path
import re,subprocess
ROOT=Path(__file__).resolve().parents[1]
old=subprocess.check_output(['git','show','ee4eca4b793311d1f41e10fb0c38b0ba3155e369:helper/src/com/extbridge/helper/ControlReceiver.java'],cwd=ROOT,text=True)
root=ROOT/'helper/src/com/extbridge/helper/sky0458'
new=(root/'controller/ControlReceiverEntry.java').read_text()
def actions(text):
    return set(re.findall(r'"com\.extbridge\.helper(?:\.sky0458)?\.([A-Z_]+)"',text))
assert actions(old)|{'EXIT_ALL'}==actions(new)
def extras(text):
    return re.findall(r'get(?:Int|Boolean|String)Extra\("([^"]+)"',text)
assert extras(old)==extras(new),(extras(old),extras(new))
assert new.index('if (!isTrustedBroadcastSender(context))')<new.index('if (internal() || service.stopping())')<new.index('PeerTrustService.daemonBinderPush(')<new.index('intent.getExtras()')<new.index('service.binderPush(context,cb)')
assert 'finally {\n                pr.finish();' in new
assert 'ManifestComponents.CONTROL_INTERNAL.equals(getClass().getName())' in new
print('PASS legacy control actions, extras, trusted UID/manifest gate before callback Binder and async finish')
