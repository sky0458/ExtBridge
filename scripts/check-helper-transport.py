#!/usr/bin/env python3
"""Frozen T4 security-sensitive transport bodies must remain unchanged."""
from pathlib import Path
import subprocess
import re
ROOT=Path(__file__).resolve().parents[1]
base="8913826725f0e2407fa3d9e483108a779499c858"
daemon="bridge/src/com/extbridge/daemon/SkyBridgeDaemon.java"
old=subprocess.check_output(["git","show",base+":"+daemon],cwd=ROOT,text=True)
new=(ROOT/"bridge/src/com/extbridge/daemon/repo/manager/AndroidHelperTransport.java").read_text()
def body(source,name):
    m=re.search(r'^    (?:private|public) (?:static )?\w+ '+name+r'\([^\n]*\) \{',source,re.M)
    assert m,name
    start=source.index("{",m.end()-1);end=source.index("\n    }",start)+6
    return source[start:end]
for name in ("isHelperProcessRunning","isVerifiedHelperProviderOwner","callHelperProvider","sendBinderFallbackBroadcast","callProviderViaAm","fixShellContext","startHelperService"):
    expected=body(old,name).replace("sCtx","context.get()").replace("getVerifiedHelperUid()","verifiedUid.getAsInt()")
    assert expected==body(new,name),name
print("PASS seven verified Helper transport bodies source-identical (context/verified UID port normalized)")
