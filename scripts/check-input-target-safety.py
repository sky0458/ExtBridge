#!/usr/bin/env python3
"""Actual input event construction preserved; non-default stamp fail-closed is explicit."""
from pathlib import Path
import subprocess,re
ROOT=Path(__file__).resolve().parents[1]
old=subprocess.check_output(["git","show","3197add8f88a8dd4374a51bb0e9b18d20d88c7de:bridge/src/com/extbridge/daemon/SkyBridgeDaemon.java"],cwd=ROOT,text=True)
new=(ROOT/"bridge/src/com/extbridge/daemon/repo/manager/AndroidInputEventRepository.java").read_text()
def body(s,name):
    m=re.search(r'^    (?:private static|public) (?:void|boolean|InjectionOutcome) '+name+r'\([^)]*\)(?: throws Exception)?\s*\{',s,re.M);assert m,name
    return s[m.end():s.index("\n    }",m.end())]
for name in ("dispatchTouchMotionWithDownTime","dispatchMouseMotion"):
    expected=body(old,name).replace("invokeInjectInput(ev, targetDisplayId)","invokeInjectInputMode(ev,targetDisplayId,0)").replace("sMouseDownTime","mouseDownTime")
    assert expected==body(new,name),name
# Only accepted safety change: if explicit target cannot be stamped, return
# before any reflection-based android inject call; capture one Method snapshot.
actual=body(new,"invokeDetailed")
guard=actual.index("if(!targetAddressable.test(targetDisplayId,setter!=null))")
stamp=actual.index("setter.invoke(ev,targetDisplayId)")
send=actual.index("inject.invoke(manager,ev,mode)")
assert guard<stamp<send and "return new InjectionOutcome(false,false);" in actual[guard:stamp]
assert "EXTBRIDGE_INJECT_DISPLAY_ID_UNAVAILABLE" in actual[guard:stamp]
assert "return invokeDetailed(ev,targetDisplayId,0);" in actual
print("PASS original touch/mouse event construction/recycle and non-default target stamp guard before inject")
