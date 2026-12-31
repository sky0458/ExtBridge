#!/usr/bin/env python3
"""Source golden for mechanically extracted v1 Helper Parcel operations.

The fixed T1 tree is published, so CI and a local equivalent tree use identical
pre-migration data. This doesn't replace Android Binder round-trip testing.
"""
from pathlib import Path
import re
import subprocess

ROOT=Path(__file__).resolve().parents[1]
HELPER="helper/src/com/extbridge/helper/sky0458/"
BASE_TREE="cc485ce80c8f2783cab2348ece213b1104fa79de"
OPS={
 "LegacyInputWireRepository":["toggleInput","setInputMode","sendBack","sendHome","sendMouse","sendKey","sendAscii","sendPaste","sendSideTouch","sendCapturedMirrorMouse","notifyMirrorEdgeHover"],
 "LegacyDisplayWireRepository":["rebuild","applyConfigDetailed","setMirrorMode","setFullscreenPolicy","setRotation","setMirrorSideMode"],
 "LegacyTaskWireRepository":["relaunchLauncher","launchComponent","getTasks","switchToTask","minimizeToExtHome","removeTask","prepareAppLaunch","getAllAppModes","setAppMode","resetAllAppModes","splitActionDetailed","toggleTaskFreeform"],
 "LegacySystemWireRepository":["getSysStatus","execSysAction","getMirrorTelemetry","ensureAppWidgetPermission","shutdownDaemon"],
 "LegacyGraphicsWireRepository":["getWallpaperBitmap","captureTaskSnapshot","captureTaskSnapshotInternal"],
 "LegacyWireTransport":["simpleCall","simpleOneWay"]
}
TYPES={"getTasks":"TaskEntry","getSysStatus":"SysStatus","getMirrorTelemetry":"MirrorTelemetry",
       "applyConfigDetailed":"ApplyResult","splitActionDetailed":"SplitResult",
       "captureTaskSnapshot":"TaskSnapshotData","captureTaskSnapshotInternal":"TaskSnapshotData"}
LEXER=re.compile(r'//[^\n]*|/\*.*?\*/|"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'|[{}]',re.S)
def body(source,name):
    match=re.search(r'^    (?:public |private )?static [^\n(]+\b'+name+r'\([^\n]*\) \{',source,re.M)
    assert match,name
    start=source.index("{",match.end()-1);level=0
    for token in LEXER.finditer(source,start):
        if token.group()=="{":level+=1
        elif token.group()=="}":
            level-=1
            if level==0:return source[start:token.end()]
    raise AssertionError(name)
old=subprocess.check_output(["git","show",BASE_TREE+":"+HELPER+"BridgeClient.java"],cwd=ROOT,text=True)
facade=(ROOT/HELPER/"controller/BridgeClient.java").read_text()
adapter=(ROOT/HELPER/"repo/manager/AndroidLegacyClientRepository.java").read_text()
assert "android:name=\".app.HelperApplication\"" in (ROOT/"helper/AndroidManifest.xml").read_text()
assert "BridgeClient.install(" in (ROOT/HELPER/"app/HelperApplication.java").read_text()
assert "Parcel.obtain" not in facade and ".transact(" not in facade, "raw wire returned to facade"
count=0
for cls,names in OPS.items():
    source=(ROOT/HELPER/"repo/manager"/(cls+".java")).read_text()
    for name in names:
        before=body(old,name)
        after=body(source,name)
        before=before.replace("simpleCall(","LegacyWireTransport.simpleCall(").replace("simpleOneWay(","LegacyWireTransport.simpleOneWay(")
        if name in TYPES:
            type_name=TYPES[name]
            if name in ("getTasks","captureTaskSnapshot","captureTaskSnapshotInternal"):
                before=before.replace("new "+type_name+"()","factory.get()").replace("List<"+type_name+">","List<T>").replace(type_name+" ","T ")
                if name=="captureTaskSnapshot":
                    before=before.replace("live, false)","live, false, factory)").replace("live, true)","live, true, factory)")
            else:
                before=re.sub(r"\b"+type_name+r" (\w+) = new "+type_name+r"\(\);",r"T \1 = value;",before)
        assert before==after,"v1 client wire body divergence: "+name
        if name not in ("simpleCall","simpleOneWay","captureTaskSnapshotInternal"):
            assert "service()."+name+"(" in facade and cls+"."+name+"(" in adapter,"UI facade not routed: "+name
        count+=1
assert count==39,count
print(f"PASS all {count} extracted v1 client wire bodies source-identical (DTO allocation and static adapter qualifier normalized)")
