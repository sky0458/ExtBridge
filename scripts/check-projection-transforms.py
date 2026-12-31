#!/usr/bin/env python3
from pathlib import Path
import re
import subprocess
ROOT=Path(__file__).resolve().parents[1]
old=subprocess.check_output(["git","show","a862e42990a371647412817186bf0ca9aa40d9f7:bridge/src/com/extbridge/daemon/SkyBridgeDaemon.java"],cwd=ROOT,text=True)
owner=(ROOT/"bridge/src/com/extbridge/daemon/repo/manager/AndroidProjectionResources.java").read_text()
actual=(ROOT/"bridge/src/com/extbridge/daemon/app/DaemonApplication.java").read_text()
def body(source,name,kind):
    m=re.search(r'^    '+kind+r' '+name+r'\([^)]*\)(?: throws Exception)? \{',source,re.M);assert m,name
    return source[m.end():source.index("\n    }",m.end())]
def norm(s):
    return s.replace("OUTPUT_RESOURCES.","").replace("newSurfaceTx()","AndroidSurfaceTransactions.newSurfaceTx()").replace("closeSurfaceTx(","AndroidSurfaceTransactions.closeSurfaceTx(")
def compact(s):return re.sub(r'\s+','',s)
a=old.index("            Object tx = newSurfaceTx();",old.index("    private static boolean updateMirrorGeometry"))
b=old.index("            if (notifyOnChange && changed)",a)
mirror=norm(old[a:b]).replace("sPhysW","physW").replace("sPhysH","physH").replace("sMirrorSideMode","sideMode").replace("EDGE_MARGIN_MIN_PX","edgeMarginPx")
assert compact(mirror)==compact(body(owner,"applyMirrorLayout","public void"))
desktop=norm(body(old,"applySurfaceTransform","private static boolean")).replace("int rot = normalizeRot(sVirtRot);","").replace("sPhysW","physW").replace("sPhysH","physH").replace("sVirtW","virtW").replace("sVirtH","virtH")
assert compact(desktop)==compact(body(owner,"applyDesktopTransform","public boolean"))
original=body(old,"reassert","private static boolean")
start=original.index("            if (sExtId <= 0");end=original.index("            Object result=",start)
assert "findExternalDisplay()==null" in original[start:end]
reassert=norm(original[:start]+original[end:]).replace("sMReplaceContent.invoke(sWm,sExtId,getRootSc())","replaceContent.invoke(wm,extId,getRootSc())").replace("return legacyProjectionAccepted=false","return false").replace("return legacyProjectionAccepted=true","return true")
assert compact(reassert)==compact(body(owner,"reassert","public boolean"))
runtime=(ROOT/"bridge/src/com/extbridge/daemon/domain/ProjectionRuntimeDomain.java").read_text()
selected=(ROOT/"bridge/src/com/extbridge/daemon/repo/manager/AndroidSelectedLegacyDisplay.java").read_text()
assert 'repo.resolvedExternalId()!=extId' in runtime and 'matches.test(target.id,target.generation)' in selected
assert 'AndroidScreenRepository.matchesLegacy(d,target)?d:null' in selected
assert 'SELECTED_PLATFORM.resolve(LIFECYCLE.target(),LIFECYCLE.suspended())' in actual
print("PASS original mirror clipping, desktop transform and reassert platform bodies source-identical; selected lease guard retained")
