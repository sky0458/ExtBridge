#!/usr/bin/env python3
"""Check original SurfaceControl reflection and ordered call-site sequence."""
from pathlib import Path
import subprocess
import re
ROOT=Path(__file__).resolve().parents[1]
base="8913826725f0e2407fa3d9e483108a779499c858"
path="bridge/src/com/extbridge/daemon/SkyBridgeDaemon.java"
old=subprocess.check_output(["git","show",base+":"+path],cwd=ROOT,text=True)
actual=(ROOT/path).read_text()
new=(ROOT/"bridge/src/com/extbridge/daemon/repo/manager/AndroidSurfaceTransactions.java").read_text()
def body(source,name):
    m=re.search(r'^    (?:private|public) static \w+ '+name+r'\([^\n]*\)(?: throws Exception)? \{',source,re.M)
    assert m,name
    return source[source.index("{",m.end()-1):source.index("\n    }",m.end())+6]
for name in ("initSurfaceReflection","newSurfaceTx","closeSurfaceTx"):
    assert body(old,name)==body(new,name),"reflection change "+name
remove=old.index("    private static void initSurfaceReflection()");end=old.index("    private static void initUserPreferredModeReflection()",remove)
old=old[:remove]+old[end:]
mapping={"SetLayer":"setLayer","SetColor":"setColor","SetAlpha":"setAlpha","SetWindowCrop":"setWindowCrop","SetCrop":"setCrop","SetPosition":"setPosition","SetScale":"setScale","SetMatrix":"setMatrix","Show":"show","Hide":"hide","Reparent":"reparent","Remove":"remove","Apply":"apply","ApplySync":"applySync"}
for k,v in mapping.items():old=old.replace("sTx"+k+".invoke(","AndroidSurfaceTransactions."+v+"(")
old=old.replace("sScRelease.invoke(","AndroidSurfaceTransactions.release(")
for source_field,method in (("sTxSetCrop","hasCrop"),("sTxApplySync","hasApplySync"),("sScRelease","hasRelease")):old=old.replace(source_field+" != null","AndroidSurfaceTransactions."+method+"()")
# All 78 actual transaction call-site lines are now owned by platform
# components. Assemble the original semantic order from the actual methods,
# not from synthetic copies or bypassed/ignored lines.
resource=(ROOT/"bridge/src/com/extbridge/daemon/repo/manager/AndroidProjectionResources.java").read_text()
attachment=(ROOT/"bridge/src/com/extbridge/daemon/repo/manager/AndroidProjectionAttachmentPlatform.java").read_text()
renderer=(ROOT/"bridge/src/com/extbridge/daemon/repo/manager/AndroidMirrorCursorRenderer.java").read_text()
parts=[]
for source,method in [(resource,"prepareDesktopSurface"),(attachment,"desktopMirrorFallback"),(resource,"prepareMirrorLayers"),(resource,"releaseFailedSide"),(renderer,"render"),(resource,"applyMirrorLayout"),(resource,"applyDesktopTransform"),(resource,"reassert"),(resource,"releaseLayers")]:
    marker=re.search(r'^    public (?:void|boolean|int) '+method+r'\([^)]*\)(?:\s*throws Exception)?\s*\{',source,re.M)
    assert marker,method
    value=source[marker.end():source.index("\n    }",marker.end())]
    value=re.sub(r'(?<![\w.])get([A-Z][A-Za-z0-9]+)\(\)',r's\1',value)
    value=re.sub(r'resources\.get([A-Za-z0-9]+)\(\)',r's\1',value)
    value=value.replace("AndroidSurfaceTransactions.closeSurfaceTx(","closeSurfaceTx(")
    if method=="prepareDesktopSurface":
        value=re.sub(r'\bwidth\b','sVirtW',value);value=re.sub(r'\bheight\b','sVirtH',value)
    for before,after in (("physW","sPhysW"),("physH","sPhysH"),("virtW","sVirtW"),("virtH","sVirtH"),("sideMode","sMirrorSideMode"),("edgeMarginPx","EDGE_MARGIN_MIN_PX")):
        value=re.sub(r'\b'+before+r'\b',after,value)
    parts.append(value)
actual="\n".join(parts)
names="|".join(list(mapping.values())+["release"])
def call_lines(source):
    return [line.strip() for line in source.splitlines() if re.search(r'AndroidSurfaceTransactions\.('+names+r')\(',line)]
assert len(call_lines(old))==78 and call_lines(old)==call_lines(actual),"Surface transaction call sites changed"
print(f"PASS {len(call_lines(actual))} Surface transaction call-site lines and three reflection bodies source-identical (typed adapter normalized)")
