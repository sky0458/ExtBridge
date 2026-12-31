#!/usr/bin/env python3
"""Inventory every shipped Java/Kotlin source and report actual layer migration debt.

Default: report, not success for architecture. --require-full exits 1 for any
unclassified legacy source or forbidden source reference. This is a lexical
source check, not a bytecode/reflection or component-level dependency proof.
"""
from pathlib import Path
import argparse
import collections
import re

ROOT = Path(__file__).resolve().parents[1]
ROOTS = ("common/src", "bridge/src", "helper/src")
LAYERS = {
    "model": {"model", "protocol"}, "protocol": {"model", "protocol"},
    "controller": {"controller", "service", "model", "protocol"},
    "service": {"service", "domain", "model", "protocol"},
    "domain": {"domain", "repo", "model", "protocol"},
    "repo": {"repo", "model", "protocol"},
    "app": {"app", "controller", "service", "domain", "repo", "model", "protocol"},
}
PREFIX = re.compile(r"^com\.extbridge\.(?:common|daemon|helper\.sky0458)(?:\.(.*))?$")
TOKENS = re.compile(r'/\*.*?\*/|//[^\n]*|"""[\s\S]*?"""|"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'', re.S)
REF = re.compile(r'(?<![\w.])com\.extbridge\.(?:common|daemon|helper\.sky0458)(?:\.[A-Za-z_$][\w$]*)+')
ANDROID_REF = re.compile(r'(?<![\w.])androidx?(?:\.[A-Za-z_$][\w$]*)+')
IMPORT = re.compile(r'^\s*import\s+(?:static\s+)?([\w.$*]+)', re.M)
PACKAGE = re.compile(r'^\s*package\s+([\w.]+)', re.M)
WORD = re.compile(r'\b[A-Za-z_$][\w$]*\b')
DECL = re.compile(r'\b(?:class|interface|enum(?:\s+class)?|object|record)\s+([A-Za-z_$][\w$]*)')


def lexical(text):
    # preserve lines, but not comment/string example references
    return TOKENS.sub(lambda m: '\n' * m.group(0).count('\n') or ' ', text)


def layer_of(package):
    match = PREFIX.fullmatch(package)
    if not match:
        return "legacy"
    first = (match.group(1) or "").split(".")[0]
    return first if first in LAYERS else "legacy"


def allowable(src, target):
    return src == "legacy" or target in LAYERS[src]


def self_test():
    assert layer_of("com.extbridge.daemon.repo.manager") == "repo"
    assert layer_of("com.extbridge.helper.sky0458") == "legacy"
    assert layer_of("com.extbridge.helper.sky0458.ui") == "legacy"
    assert not allowable("controller", "repo")
    assert not allowable("domain", "controller")
    assert not allowable("repo", "legacy")
    assert not allowable("service", "app")
    assert allowable("domain", "repo")
    assert allowable("app", "repo")
    assert not REF.search(lexical('/* com.extbridge.daemon.Legacy */ "\\\"com.extbridge.daemon.Legacy"'))
    assert REF.search(lexical('com.extbridge.daemon.repo.Manager.call()'))


def generated_resources():
    # Android Gradle namespace creates R; it isn't a handwritten business class.
    cfg=(ROOT/"helper/build.gradle.kts").read_text()
    match=re.search(r'^\s*namespace\s*=\s*"([\w.]+)"',cfg,re.M)
    assert match,"Android namespace absent"
    return match.group(1)+".R"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--require-full", action="store_true")
    args = parser.parse_args()
    self_test()
    files = []
    packages = collections.defaultdict(set)
    symbols = {}
    for base in ROOTS:
        for path in sorted((ROOT / base).rglob("*")):
            if path.suffix not in (".java", ".kt"):
                continue
            source = lexical(path.read_text(encoding="utf-8"))
            package = PACKAGE.search(source)
            assert package, f"Missing package: {path}"
            package = package.group(1)
            files.append((path, source, package, layer_of(package)))
            # Include Kotlin multi-type files and nested names (conservative).
            names = {path.stem, *DECL.findall(source)}
            packages[package].update(names)
            for name in names:
                symbols[package+"."+name] = layer_of(package)
    if not files:
        raise AssertionError("No shipped Java/Kotlin sources discovered")

    generated_r=generated_resources()
    resource_usage=set()
    debt = collections.defaultdict(set)
    legacy = []
    count = collections.Counter()

    def reference_layer(name):
        # Prefer a declared class over a package-shaped prefix; an unclassified
        # class used as a qualified reference must never escape the check.
        parts = name.split(".")
        for end in range(len(parts), 0, -1):
            prefix = ".".join(parts[:end])
            if prefix in symbols:
                return symbols[prefix]
        return layer_of(name if name.endswith(".*") else ".".join(parts[:-1]))

    for path, source, package, layer in files:
        name = str(path.relative_to(ROOT))
        count[layer] += 1
        if layer == "legacy":
            legacy.append(name)
            continue
        body = PACKAGE.sub("", IMPORT.sub("", source))
        refs = set(IMPORT.findall(source)) | set(REF.findall(body)) | set(ANDROID_REF.findall(body))
        # Explicitly resolve package-local references, which don't need imports.
        own = {path.stem, *DECL.findall(source)}
        for word in set(WORD.findall(body)) & (packages[package] - own):
            refs.add(package+"."+word)
        for ref in refs:
            if ref.startswith(("android.", "androidx.")) and layer in ("model", "protocol", "service", "domain"):
                debt[name].add(layer+" -> Android: "+ref)
            if ref==generated_r or ref.startswith(generated_r+"."):
                resource_usage.add(name)
                if layer not in ("controller","app"):
                    debt[name].add(layer+" -> generated Android resources: "+ref)
                continue
            if PREFIX.fullmatch(ref):
                target = reference_layer(ref)
                if not allowable(layer, target):
                    debt[name].add(layer+" -> "+target+": "+ref)

    print("FULL ARCHITECTURE SOURCE INVENTORY: "+", ".join(f"{k}={v}" for k,v in sorted(count.items())))
    for name in legacy:
        print("DEBT unclassified: "+name)
    for name in sorted(debt):
        for reason in sorted(debt[name]):
            print(f"DEBT dependency: {name}: {reason}")
    print(f"Generated Android R from Gradle namespace: {len(resource_usage)} callers checked")
    failed = bool(legacy or debt)
    print(f"FULL ARCHITECTURE {'INCOMPLETE' if failed else 'SOURCE CHECK PASSED'}: {len(files)} files, "
          f"{len(legacy)} unclassified, {len(debt)} with forbidden references; "
          "runtime/bytecode/component check separate")
    return int(args.require_full and failed)


if __name__ == "__main__":
    raise SystemExit(main())
