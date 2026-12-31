#!/usr/bin/env python3
"""Preserve original wallpaper cache, file/Drawable fallback and JPEG budget."""
from pathlib import Path
import subprocess
ROOT=Path(__file__).resolve().parents[1]
old=subprocess.check_output(["git","show","0fc8eb74f75ac276ad7722eb3583e3cfb9200fe1:bridge/src/com/extbridge/daemon/SkyBridgeDaemon.java"],cwd=ROOT,text=True)
new=(ROOT/"bridge/src/com/extbridge/daemon/repo/manager/AndroidWallpaperRepository.java").read_text()
def body(s):
    a=s.index("byte[] getWallpaperBytes(boolean force) {");start=s.index("{",a);return s[start:s.index("\n    }",start)+6]
assert body(old).replace("sCtx.getSystemService","context.get().getSystemService")==body(new)
print("PASS wallpaper decoding/cache/resource body source-identical")
