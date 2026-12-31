"""Emit only public fork certificate pin. Unsigned verification has an impossible empty pin."""
from pathlib import Path
import os, re
pin = os.environ.get("EXTBRIDGE_FORK_CERT_SHA256", "").strip().lower()
official = "e4f67b3012a16633006c64bfc9d5a95c7bdda10826bd729777c2a3066f49117c"
if pin and (not re.fullmatch("[a-f0-9]{64}", pin) or pin == official):
    raise SystemExit("Invalid independent fork signing certificate SHA-256")
out = Path("build/generated/identity/com/extbridge/common/protocol/ForkIdentity.java")
out.parent.mkdir(parents=True, exist_ok=True)
out.write_text('package com.extbridge.common.protocol;\npublic final class ForkIdentity {\n'
               '    private ForkIdentity() {}\n'
               '    public static final String PACKAGE = "com.extbridge.helper.sky0458";\n'
               f'    public static final String CERT_SHA256 = "{pin}";\n'
               '}\n', encoding="utf-8")
