#!/usr/bin/env python3
"""Golden seven desktop/mirror/side/cursor create and fallback routines."""
from pathlib import Path
import subprocess
import re
ROOT=Path(__file__).resolve().parents[1]
old=subprocess.check_output(["git","show","ec9f0c121608a4ce98a9e97d7029e0fe4ef58d9f:bridge/src/com/extbridge/daemon/SkyBridgeDaemon.java"],cwd=ROOT,text=True)
owner=(ROOT/"bridge/src/com/extbridge/daemon/repo/manager/AndroidProjectionResources.java").read_text()
def cut(source,from_text,to_text,start=0):
    a=source.index(from_text,start);return source[a:source.index(to_text,a)]
def body(name):
    m=re.search(r'^    public (?:void|boolean|int) '+name+r'\([^\n]*\)(?: throws Exception)?[ ]*\{',owner,re.M);assert m,name
    return owner[m.end():owner.index("\n    }",m.end())]
def norm(s):
    return s.replace("OUTPUT_RESOURCES.","").replace("newSurfaceTx()","AndroidSurfaceTransactions.newSurfaceTx()").replace("closeSurfaceTx(","AndroidSurfaceTransactions.closeSurfaceTx(").replace("VIRTUALS.","virtuals.")
def compact(s):return re.sub(r'\s+','',s)
d=old.index("    private static void attachDisplay")
m=old.index("    private static void attachMirrorDisplay")
c=old.index("    private static void initMirrorCursorOverlay")
expected={
"prepareDesktopSurface":norm(cut(old,"            Object bRoot = bCls.getConstructor().newInstance();","            // Build VirtualDisplayConfig",d)).replace("sVirtW","width").replace("sVirtH","height").replace("sVirtFps","fps").replace('sRenderMode = "BBQ";','renderMode.accept("BBQ");').replace('sRenderMode = "MIRROR";','renderMode.accept("MIRROR");')+"return bbqOk;",
"createDesktopDisplay":norm(cut(old,"            // Build VirtualDisplayConfig","            if (OUTPUT_RESOURCES.getVd() == null",d)).replace("sVirtW","width").replace("sVirtH","height").replace("sVirtDpi","dpi").replace("sVirtFps","fps").replace("sDm","dm").replace("int vdFlags = (sFullscreenPolicy == 1) ? VD_FLAGS_DEX_FIXED : VD_FLAGS_COMPAT;",""),
"prepareMirrorLayers":norm(cut(old,"            Object bRoot = bCls.getConstructor().newInstance();","            boolean sideReady = false;",m)),
"prepareSideSurface":norm(cut(old,"                    Object bSide = bCls.getConstructor().newInstance();","                    if (OUTPUT_RESOURCES.getSideSurf() != null)",m)).replace("sPhysW","width").replace("sPhysH","height"),
"createSideDisplay":norm(cut(old,"                        Class<?> vdcBCls","                        if (OUTPUT_RESOURCES.getSideVd() != null && OUTPUT_RESOURCES.getSideVd().getDisplay() != null) {\n                            sSideVdId",m)).replace("sPhysW","width").replace("sPhysH","height").replace("sideDpi","dpi").replace("clampFps(sPhysFps, 60f)","fps").replace("sDm","dm")+"return chosenFlags;",
"releaseFailedSide":norm(cut(old,"                    try { if (OUTPUT_RESOURCES.getSideVd()","                    sSideVdId = -1;",m)).replace("sSideVdId","id"),
"prepareMirrorCursor":norm(cut(old,"            Object bWrap = bCls.getConstructor().newInstance();","            sMirCursorVisible = false;",c)),
}
for name,original in expected.items():assert compact(original)==compact(body(name)),name
print("PASS seven original projection create/fallback bodies source-identical (owner/parameter normalization)")
