#!/usr/bin/env python3
"""Actual resource transfer golden: old cleanup operations moved, not dropped."""
from pathlib import Path
import re
import subprocess
ROOT=Path(__file__).resolve().parents[1]
old=subprocess.check_output(["git","show","b70123449064cf89519b47e691da91b7f74872f8:bridge/src/com/extbridge/daemon/SkyBridgeDaemon.java"],cwd=ROOT,text=True)
actual=(ROOT/"bridge/src/com/extbridge/daemon/app/DaemonApplication.java").read_text()
owner=(ROOT/"bridge/src/com/extbridge/daemon/repo/manager/AndroidProjectionResources.java").read_text()
fields=["sVd","sBbq","sSurf","sSt","sRootSc","sBgSc","sScaleSc","sMirrorSc","sSideVd","sSideBbq","sSideSurf","sSideMirSc","sMir0WrapSc","sMir0BgSc","sMir0Sc","sMirCursorWrapSc","sMirCursorSc","sMirCursorBbq","sMirCursorSurf"]
for field in fields:
    assert re.search(r'private volatile \w+ '+field+r';',owner),field
    assert not re.search(r'\b'+field+r'\b',actual),field
def compact(s):return re.sub(r'\s+','',s)
def method(source,name,indent):
    pattern=r'^'+(' '*indent)+r'public void '+name+r'\([^\n]*\)\{'
    m=re.search(pattern,source,re.M);assert m,name
    a=source.index("{",m.end()-1);b=source.index("\n"+' '*indent+"}",a)+indent+2
    return source[a:b]
for name in ("releaseQueues","releaseSurfaces","releaseLayers"):
    original=method(old,name,16).replace("newSurfaceTx()","AndroidSurfaceTransactions.newSurfaceTx()").replace("closeSurfaceTx(tx)","AndroidSurfaceTransactions.closeSurfaceTx(tx)")
    assert compact(original)==compact(method(owner,name,4)),name
    assert f"public void {name}(){{OUTPUT_RESOURCES.{name}();}}" in actual
assert "OUTPUT_RESOURCES.releaseDesktop(DaemonApplication.LIFECYCLE.desktopId());LIFECYCLE.clearCreated();OUTPUT_RESOURCES.releaseSide(DaemonApplication.LIFECYCLE.sideId());" in compact(actual)
assert compact(method(owner,"releaseDesktop",4))=="{try{if(sVd!=null){virtuals.release(sVd,id);sVd=null;}}catch(Throwableignored){}}"
assert compact(method(owner,"releaseSide",4))=="{try{if(sSideVd!=null){virtuals.release(sSideVd,id);sSideVd=null;}}catch(Throwableignored){}}"
print("PASS all 19 projection handles private to owner, original cleanup/release order and exception behavior")
