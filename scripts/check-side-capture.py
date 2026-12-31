#!/usr/bin/env python3
"""Actual legacy display-0 component launch and view lifecycle constants."""
from pathlib import Path
import re,subprocess
ROOT=Path(__file__).resolve().parents[1]
old=subprocess.check_output(['git','show','ee4eca4b793311d1f41e10fb0c38b0ba3155e369:helper/src/com/extbridge/helper/SideMouseCaptureActivity.java'],cwd=ROOT,text=True)
root=ROOT/'helper/src/com/extbridge/helper/sky0458'
repo=(root/'repo/manager/AndroidSideCaptureRepository.java').read_text()
entry=(root/'controller/SideMouseCaptureEntry.java').read_text()
def launch(s):
    a=s.index('void launch(Context ctx)');b=s.index('        try {',a);e=s.index('\n    }',b)+6;return s[b:e]
assert launch(old).replace('new Intent(ctx, SideMouseCaptureActivity.class)','new Intent().setClassName(ctx,ManifestComponents.SIDE_CAPTURE)')==launch(repo)
assert re.findall(r'mUiHandler.postDelayed\(mCaptureWatchdog, (\d+L)\)',old)==re.findall(r'mUiHandler.postDelayed\(mCaptureWatchdog, (\d+L)\)',entry)
assert 'CapturedPointerEntry.handle' in entry and 'CapturedPointerEntry.current(token)' in entry
assert '()->client.sendCapturedMirrorMouse(5,0f,0f,0f)' in (root/'app/HelperApplication.java').read_text()
print('PASS display-0 fallback launch options, watchdog timings and explicit v1 capture-release route')
