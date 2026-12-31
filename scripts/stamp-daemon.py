"""Bind the embedded JAR to the generated identity used by both compilation paths."""
from pathlib import Path
import hashlib, os, re, zipfile
jar=Path("helper/assets/extbridge.jar")
pin=os.environ.get("EXTBRIDGE_FORK_CERT_SHA256","").strip().lower()
if pin and not re.fullmatch("[a-f0-9]{64}",pin): raise SystemExit("Invalid fork pin")
generated=Path("build/generated/identity/com/extbridge/common/protocol/ForkIdentity.java")
if f'CERT_SHA256 = "{pin}"' not in generated.read_text(): raise SystemExit("Generated identity mismatch")
with zipfile.ZipFile(jar) as z:
    dex=z.read("classes.dex")
    if b"Lcom/extbridge/daemon/SkyBridgeDaemon;" not in dex or b"com.extbridge.helper.sky0458" not in dex:
        raise SystemExit("Wrong daemon runtime identity")
    if pin and pin.encode() not in dex: raise SystemExit("Pinned certificate is absent from dex")
# stamp path is build/generated/identity/daemon.properties
stamp=Path("build/generated/identity/daemon.properties")
stamp.write_text("sha256="+hashlib.sha256(jar.read_bytes()).hexdigest()+"\npin="+pin+"\n",encoding="ascii")
