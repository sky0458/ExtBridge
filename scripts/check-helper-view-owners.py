#!/usr/bin/env python3
"""Old blackout window and package presentation source bodies preserved."""
from pathlib import Path
import subprocess
import re
ROOT=Path(__file__).resolve().parents[1]
h="helper/src/com/extbridge/helper/sky0458/"
base="b70123449064cf89519b47e691da91b7f74872f8"
old=subprocess.check_output(["git","show",base+":"+h+"BridgeService.java"],cwd=ROOT,text=True)
def body(source,name):
    m=re.search(r'^    (?:private|public) \w+ '+name+r'\([^\n]*\) \{',source,re.M)
    assert m,name
    return source[source.index("{",m.end()-1):source.index("\n    }",m.end())+6]
window=(ROOT/h/"controller/components/BlackoutWindow.java").read_text()
for name,target in (("attachBlackoutOverlay","attach"),("removeBlackoutOverlay","remove")):
    expected=body(old,name).replace("NavAssistService a11y = NavAssistService.getInstance();","Context a11y = accessibility.get();").replace("mDm","displayManager.get()").replace("mHandler","handler.get()").replace("Settings.canDrawOverlays(this)","Settings.canDrawOverlays(context)").replace("ctx0 = createDisplayContext(disp0);","ctx0 = context.createDisplayContext(disp0);").replace("(WINDOW_SERVICE)","(Context.WINDOW_SERVICE)").replace("wm0 = (WindowManager) getSystemService","wm0 = (WindowManager) context.getSystemService").replace("setDexBlackout(false);","restore.run();")
    assert expected==body(window,target),name
repo=(ROOT/h/"repo/manager/AndroidPackagePresentationRepository.java").read_text()
for name in ("cloneDrawable","getCachedIcon","getCachedLabel","resolvePkgLabel"):
    assert body(old,name).replace("getResources()","context.getResources()").replace("getPackageManager()","context.getPackageManager()")==body(repo,name),name
print("PASS original blackout window and four icon/label cache bodies source-identical (owner ports normalized)")
