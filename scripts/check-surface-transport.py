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
# Resource ownership and create bodies are independently verified. Reinsert
# their actual typed transaction sequences at the original call positions.
resource=(ROOT/"bridge/src/com/extbridge/daemon/repo/manager/AndroidProjectionResources.java").read_text()
def resource_body(name):
    marker=re.search(r'^    public (?:void|boolean|int) '+name+r'\([^)]*\)(?: throws Exception)?[ ]*\{',resource,re.M)
    assert marker,name
    return resource[marker.end():resource.index("\n    }",marker.end())]
for method in ("prepareDesktopSurface","prepareMirrorLayers","releaseFailedSide","releaseLayers","applyMirrorLayout","applyDesktopTransform","reassert"):
    pattern=r'^.*OUTPUT_RESOURCES\.'+method+r'\([^;]*\);[^\n]*$'
    value=resource_body(method)
    value=re.sub(r'(?<![\w.])get([A-Z][A-Za-z0-9]+)\(\)',r's\1',value)
    value=value.replace("AndroidSurfaceTransactions.closeSurfaceTx(","closeSurfaceTx(")
    if method=="prepareDesktopSurface":
        value=re.sub(r'\bwidth\b','sVirtW',value)
        value=re.sub(r'\bheight\b','sVirtH',value)
    for before,after in (("physW","sPhysW"),("physH","sPhysH"),("virtW","sVirtW"),("virtH","sVirtH"),("sideMode","sMirrorSideMode"),("edgeMarginPx","EDGE_MARGIN_MIN_PX")):
        value=re.sub(r'\b'+before+r'\b',after,value)
    actual,n=re.subn(pattern,lambda _:value,actual,flags=re.M)
    assert n==1,method
# Real mirror cursor transactions moved into renderer; compare its actual
# body in the legacy position (before native-mode and resize calls).
renderer=(ROOT/"bridge/src/com/extbridge/daemon/repo/manager/AndroidMirrorCursorRenderer.java").read_text()
cursor=re.search(r"^    public void render\([^\n]*\)\s*\{",renderer,re.M)
cursor_body=renderer[cursor.end():renderer.index("\n    }",cursor.end())].replace("resources.","OUTPUT_RESOURCES.")
# Original cursor render ran between attachMirrorDisplay and mirror geometry/reassert.
position=actual.index("    private static boolean updateMirrorGeometry")
actual=actual[:position]+cursor_body+"\n"+actual[position:]
actual=re.sub(r'OUTPUT_RESOURCES\.get([A-Za-z0-9]+)\(\)',r's\1',actual)
actual=actual.replace("SkyBridgeDaemon.CONFIG.physicalWidth()","sPhysW")
actual=actual.replace("SkyBridgeDaemon.CONFIG.physicalHeight()","sPhysH")
actual=actual.replace("SkyBridgeDaemon.CONFIG.physicalFps()","sPhysFps")
actual=actual.replace("SkyBridgeDaemon.CONFIG.virtualWidth()","sVirtW")
actual=actual.replace("SkyBridgeDaemon.CONFIG.virtualHeight()","sVirtH")
actual=actual.replace("SkyBridgeDaemon.CONFIG.dpi()","sVirtDpi")
actual=actual.replace("SkyBridgeDaemon.CONFIG.virtualFps()","sVirtFps")
actual=actual.replace("SkyBridgeDaemon.CONFIG.rotation()","sVirtRot")
actual=actual.replace("SkyBridgeDaemon.CONFIG.explicit()","sHasUserConf")
actual=actual.replace("SkyBridgeDaemon.CONFIG.lastPhysicalResult()","sLastPhysResult")
names="|".join(list(mapping.values())+["release"])
def call_lines(source):
    return [line.strip() for line in source.splitlines() if re.search(r'AndroidSurfaceTransactions\.('+names+r')\(',line)]
assert call_lines(old)==call_lines(actual),"Surface transaction call sites changed"
print(f"PASS {len(call_lines(actual))} Surface transaction call-site lines and three reflection bodies source-identical (typed adapter normalized)")
