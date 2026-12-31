#!/usr/bin/env python3
"""Inventory every shipped Java/Kotlin source with actual layer and component owner.

--require-full rejects unclassified source, absent ownership, forbidden
contract/adapter/feature edges. Reporting is not full architecture success.
Source lexical checks do not replace compiled or reflective call-site review.
"""
from pathlib import Path
import argparse
import collections
import functools
import json
import re
import xml.etree.ElementTree as ET

ROOT=Path(__file__).resolve().parents[1]
ROOTS=("common/src","bridge/src","helper/src")
OWNERS=json.loads((ROOT/"scripts/architecture-owners.json").read_text())
LAYERS={
    "model":{"model","protocol"},"protocol":{"model","protocol"},
    "controller":{"controller","service","model","protocol"},
    "service":{"service","domain","model","protocol"},
    "domain":{"domain","repo.contract","model","protocol"},
    "repo.contract":{"repo.contract","model","protocol"},
    "repo.manager":{"repo.manager","repo.contract","model","protocol"},
    "repo.database":{"repo.database","repo.contract","model","protocol"},
    "app":{"app","controller","service","domain","repo.contract","repo.manager","repo.database","model","protocol"},
}
BUSINESS_SAME_LAYER={"controller","service","domain","repo.contract","repo.manager","repo.database"}
PREFIX=re.compile(r"^com\.extbridge\.(?:common|daemon|helper\.sky0458)(?:\.(.*))?$")
TOKENS=re.compile(r'/\*.*?\*/|//[^\n]*|"""[\s\S]*?"""|"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'',re.S)
REF=re.compile(r'(?<![\w.])com\.extbridge\.(?:common|daemon|helper\.sky0458)(?:\.[A-Za-z_$][\w$]*)+')
ANDROID_REF=re.compile(r'(?<![\w.])androidx?(?:\.[A-Za-z_$][\w$]*)+')
IMPORT=re.compile(r'^\s*import\s+(?:static\s+)?([\w.$*]+)',re.M)
PACKAGE=re.compile(r'^\s*package\s+([\w.]+)',re.M)
WORD=re.compile(r'\b[A-Za-z_$][\w$]*\b')
DECL=re.compile(r'\b(?:class|interface|enum(?:\s+class)?|object|record)\s+([A-Za-z_$][\w$]*)')


def lexical(text):
    return TOKENS.sub(lambda m:'\n'*m.group(0).count('\n') or ' ',text)


def top_level_declarations(source):
    # Nested Reader/Writer/Config classes are not package-level symbols. Count
    # lexical brace depth so two controllers with same nested type name cannot
    # create a false cross-owner edge.
    depth=0;at=0;names=set()
    for match in DECL.finditer(source):
        before=source[at:match.start()]
        depth+=before.count("{")-before.count("}")
        if depth==0:names.add(match[1])
        at=match.start()
    return names


def layer_of(package):
    m=PREFIX.fullmatch(package)
    if not m:return "legacy"
    parts=(m.group(1) or "").split(".")
    if parts[0]=="repo":
        if len(parts)==1:return "repo.contract"
        if parts[1] in ("manager","database"):return "repo."+parts[1]
        return "legacy"
    return parts[0] if parts[0] in LAYERS else "legacy"


@functools.lru_cache(maxsize=1)
def manifest_aliases():
    """A real manifest-named empty compatibility subclass is a controller
    entrypoint, not an exception for arbitrary legacy logic. The classfile
    audit independently proves it has no fields/methods beyond the super ctor.
    """
    namespace=generated_resources().rsplit(".",1)[0]
    ns="{http://schemas.android.com/apk/res/android}"
    app=ET.parse(ROOT/"helper/AndroidManifest.xml").getroot().find("application")
    entries={namespace+e.get(ns+"name"):e for e in list(app)
           if e.tag in ("activity","service","receiver","provider")
           and (e.get(ns+"name") or "").startswith(".")}
    aliases={}
    for fqcn in entries:
        if "$" in fqcn:continue
        path=ROOT/"helper/src"/Path(*fqcn.split(".")).with_suffix(".java")
        if not path.exists():continue
        package,cls=fqcn.rsplit(".",1)
        source=lexical(path.read_text())
        target=thin_alias_target(source,package,cls)
        nested=None
        if target is None:
            shape=nested_thin_alias(source,package,cls)
            if shape is None:continue
            target,nested=shape
            # Only a real non-exported manifest nested component can inherit this alias.
            entry=entries.get(fqcn+"$"+nested)
            if entry is None or entry.get(ns+"exported")!="false":continue
        assert layer_of(target.rsplit(".",1)[0])=="controller",f"alias target not controller: {fqcn}"
        target_path=ROOT/"helper/src"/Path(*target.split("."))
        assert any(target_path.with_suffix(ext).exists() for ext in (".java",".kt")) and owner_of(target),f"alias target absent/unowned: {target}"
        aliases[fqcn]=target
        if nested:aliases[fqcn+"$"+nested]=fqcn
    return aliases


def thin_alias_target(source,package,cls):
    m=re.fullmatch(r"\s*package\s+"+re.escape(package)+r"\s*;\s*public\s+(?:final\s+)?class\s+"+re.escape(cls)+r"\s+extends\s+([\w.]+)\s*\{\s*\}\s*",source)
    return m[1] if m else None


def nested_thin_alias(source,package,cls):
    # Both outer and nested declarations are empty aliases. Any own method,
    # initializer, field, additional class or external nested component fails.
    m=re.fullmatch(r"\s*package\s+"+re.escape(package)+r"\s*;\s*public\s+(?:final\s+)?class\s+"+re.escape(cls)+r"\s+extends\s+([\w.]+)\s*\{\s*public\s+static\s+(?:final\s+)?class\s+(\w+)\s+extends\s+"+re.escape(cls)+r"\s*\{\s*\}\s*\}\s*",source)
    return (m[1],m[2]) if m else None


def thin_cli_target(source,package,cls):
    pattern=(r"\s*package\s+"+re.escape(package)+r"\s*;\s*public\s+final\s+class\s+"+re.escape(cls)+
        r"\s*\{\s*private\s+"+re.escape(cls)+r"\s*\(\s*\)\s*\{\s*\}\s*"
        r"public\s+static\s+void\s+main\s*\(\s*String\[\s*\]\s*(\w+)\s*\)\s*\{\s*([\w.]+)\.main\s*\(\s*\1\s*\)\s*;\s*\}\s*\}\s*")
    match=re.fullmatch(pattern,source)
    return match[2] if match else None


@functools.lru_cache(maxsize=1)
def cli_aliases():
    # Public app_process entry is not a debt waiver: discover the name from
    # the actual fork launch script and require exactly one forwarding main.
    launch=(ROOT/"start_extbridge.sh").read_text()
    entries=set(re.findall(r"app_process\s+/data/local/tmp\s+(com\.extbridge\.daemon\.\w+)",launch))
    assert entries,"no daemon app_process entry in launch script"
    aliases={}
    for fqcn in entries:
        path=ROOT/"bridge/src"/Path(*fqcn.split(".")).with_suffix(".java")
        if not path.exists():continue
        package,cls=fqcn.rsplit(".",1)
        target=thin_cli_target(lexical(path.read_text()),package,cls)
        if target is None:continue
        target_path=ROOT/"bridge/src"/Path(*target.split(".")).with_suffix(".java")
        assert layer_of(target.rsplit(".",1)[0])=="app" and target_path.is_file() and OWNERS.get(target),target
        aliases[fqcn]=target
    return aliases


def symbol_layer(symbol):
    outer=symbol.split("$",1)[0]
    if outer in manifest_aliases():return "controller"
    if outer in cli_aliases():return "app"
    return layer_of(outer.rsplit(".",1)[0])


def owner_of(symbol):
    # Manifest aliases inherit the controller owner; actual source and bytecode must be empty.
    if symbol in OWNERS:return OWNERS[symbol]
    # Java/Kotlin nested/anonymous classes inherit their enclosing declared
    # component. Compose singleton class is named by its actual source file.
    outer=symbol.split("$",1)[0]
    if outer in OWNERS:return OWNERS[outer]
    if layer_of(outer.rsplit(".",1)[0])=="legacy":
        alias=manifest_aliases().get(outer)
        if alias:return OWNERS.get(alias)
        alias=cli_aliases().get(outer)
        if alias:return OWNERS.get(alias)
    if "$" in symbol and ".ComposableSingletons$" in symbol:
        pkg,tail=symbol.split(".ComposableSingletons$",1)
        return OWNERS.get(pkg+"."+tail.split("$",1)[0])
    return None


def allowable(src,target,src_owner=None,target_owner=None):
    if src=="legacy":return True # explicitly inventoried as debt instead
    if target not in LAYERS[src]:return False
    if not src_owner or not target_owner:return False
    if src==target and src in BUSINESS_SAME_LAYER:
        return src_owner==target_owner
    # A repo adapter can implement/use its own feature contract. Independent
    # repo features cannot call one another through a contract shortcut.
    if src in ("repo.manager","repo.database") and target=="repo.contract":
        return src_owner==target_owner
    return True


def self_test():
    assert layer_of("com.extbridge.daemon.repo.manager")=="repo.manager"
    assert layer_of("com.extbridge.helper.sky0458.repo.database")=="repo.database"
    assert layer_of("com.extbridge.daemon.repo")=="repo.contract"
    assert layer_of("com.extbridge.helper.sky0458")=="legacy"
    package="com.extbridge.helper.sky0458"
    assert thin_alias_target("package "+package+"; public class X extends "+package+".controller.Entry {} ",package,"X")==package+".controller.Entry"
    assert thin_alias_target("package "+package+"; public class X extends "+package+".controller.Entry { int hidden; }",package,"X") is None
    assert nested_thin_alias("package "+package+"; public class X extends "+package+".controller.Entry { public static class Internal extends X {} }",package,"X")== (package+".controller.Entry","Internal")
    assert nested_thin_alias("package "+package+"; public class X extends "+package+".controller.Entry { public static class Internal extends X { int x; } }",package,"X") is None
    cli="package com.extbridge.daemon; public final class FixtureCli { private FixtureCli(){} public static void main(String[] args){com.extbridge.daemon.app.Boot.main(args);} }"
    assert thin_cli_target(cli,"com.extbridge.daemon","FixtureCli")=="com.extbridge.daemon.app.Boot"
    assert thin_cli_target(cli.replace("private FixtureCli(){}","private FixtureCli(){} static int state;"),"com.extbridge.daemon","FixtureCli") is None
    assert thin_cli_target(cli.replace("Boot.main(args);","Boot.main(args); Boot.main(args);"),"com.extbridge.daemon","FixtureCli") is None
    assert not allowable("controller","repo.contract","a","a")
    assert not allowable("domain","repo.manager","a","a")
    assert not allowable("repo.manager","repo.database","a","a")
    assert not allowable("domain","domain","a","b")
    assert not allowable("repo.manager","repo.manager","a","b")
    assert allowable("domain","repo.contract","a","a")
    assert allowable("repo.manager","repo.contract","a","a")
    assert allowable("service","service","a","a")
    assert allowable("app","repo.database","a","b")
    assert not allowable("controller","service","a",None)
    assert not REF.search(lexical('/* com.extbridge.daemon.Legacy */ "\\\"com.extbridge.daemon.Legacy"'))
    assert REF.search(lexical('com.extbridge.daemon.repo.Manager.call()'))


def generated_resources():
    cfg=(ROOT/"helper/build.gradle.kts").read_text()
    m=re.search(r'^\s*namespace\s*=\s*"([\w.]+)"',cfg,re.M);assert m
    return m.group(1)+".R"


def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("--require-full",action="store_true");args=p.parse_args()
    self_test()
    print("PASS B04 source layer/owner positive and negative policy fixtures")
    files=[];symbols={};packages=collections.defaultdict(set);package_owners=collections.defaultdict(set)
    for base in ROOTS:
        for path in sorted((ROOT/base).rglob("*")):
            if path.suffix not in (".java",".kt"):continue
            source=lexical(path.read_text(encoding="utf-8"))
            m=PACKAGE.search(source);assert m,f"Missing package: {path}"
            package=m.group(1);layer=symbol_layer(package+"."+path.stem);owner=owner_of(package+"."+path.stem)
            files.append((path,source,package,layer,owner))
            names={path.stem,*top_level_declarations(source)}
            packages[package].update(names)
            if owner:package_owners[package].add(owner)
            for name in names:
                symbol=package+"."+name
                declared=owner_of(symbol)
                # Source file and top-level classes must have reviewed matching owner.
                if layer!="legacy" and declared!=owner:
                    raise AssertionError(f"owner declaration missing/mismatch: {symbol}, file owner={owner}")
                symbols[symbol]=(layer,declared)
    assert files,"No shipped sources discovered"
    for alias,target in sorted(manifest_aliases().items()):print("MANIFEST SOURCE THIN ENTRY",alias,"->",target)
    for alias,target in sorted(cli_aliases().items()):print("CLI SOURCE THIN ENTRY",alias,"->",target)
    # Known generated protocol value from build/generate-identity.py.
    symbols["com.extbridge.common.protocol.ForkIdentity"]=("protocol",owner_of("com.extbridge.common.protocol.ForkIdentity"))
    def reference(name):
        parts=name.split(".")
        for end in range(len(parts),0,-1):
            prefix=".".join(parts[:end])
            if prefix in symbols:return symbols[prefix]
        package=name.rsplit(".",1)[0]
        layer=layer_of(package)
        owner=owner_of(name)
        # Kotlin top-level functions can be imported by package name; a package
        # has one owner only when every declared file agrees.
        if owner is None and len(package_owners[package])==1:
            owner=next(iter(package_owners[package]))
        return layer,owner
    debt=collections.defaultdict(set);legacy=[];unowned=[];count=collections.Counter()
    generated_r=generated_resources();resource_usage=set()
    for path,source,package,layer,owner in files:
        name=str(path.relative_to(ROOT));count[layer]+=1
        if layer=="legacy":
            legacy.append(name);continue
        if not owner:unowned.append(name)
        if layer=="repo.contract" and not re.search(r'\binterface\s+'+re.escape(path.stem)+r'\b',source):
            debt[name].add("repo.contract contains concrete non-interface source")
        body=PACKAGE.sub("",IMPORT.sub("",source))
        imports=set(IMPORT.findall(source))
        refs=set(REF.findall(body))|set(ANDROID_REF.findall(body))
        words=set(WORD.findall(body))
        for imported in imports:
            if imported.endswith(".*") and PREFIX.fullmatch(imported):
                pkg=imported[:-2]
                # Resolve the actual declared names referenced from the wildcard;
                # never assign the entire mixed-owner package to one feature.
                refs.update(pkg+"."+word for word in (words&packages[pkg]))
                # For Kotlin package-level functions and static member imports,
                # bytecode verification resolves actual declaring types. Wildcard
                # into an inherently forbidden layer is still rejected here.
                dest=layer_of(pkg)
                if dest not in LAYERS[layer]:
                    debt[name].add(f"{layer}[{owner}] -> forbidden wildcard {dest}: {imported}")
            else:refs.add(imported)
        own={path.stem,*top_level_declarations(source)}
        for word in set(WORD.findall(body))&(packages[package]-own):refs.add(package+"."+word)
        for ref in refs:
            if ref.startswith(("android.","androidx.")) and layer in ("model","protocol","service","domain"):
                debt[name].add(layer+" -> Android: "+ref)
            if ref==generated_r or ref.startswith(generated_r+"."):
                resource_usage.add(name)
                if layer not in ("controller","app"):debt[name].add(layer+" -> generated Android R")
                continue
            if PREFIX.fullmatch(ref):
                dest,dest_owner=reference(ref)
                if not allowable(layer,dest,owner,dest_owner):
                    debt[name].add(f"{layer}[{owner}] -> {dest}[{dest_owner}]: {ref}")
    print("FULL ARCHITECTURE SOURCE INVENTORY: "+", ".join(f"{k}={v}" for k,v in sorted(count.items())))
    for name in legacy:print("DEBT unclassified: "+name)
    for name in unowned:print("DEBT missing owner: "+name)
    for name in sorted(debt):
        for reason in sorted(debt[name]):print(f"DEBT dependency: {name}: {reason}")
    print(f"Generated Android R from Gradle namespace: {len(resource_usage)} callers checked")
    failed=bool(legacy or debt or unowned)
    print(f"FULL ARCHITECTURE {'INCOMPLETE' if failed else 'SOURCE CHECK PASSED'}: {len(files)} files, {len(legacy)} unclassified, {len(unowned)} missing owners, {len(debt)} with forbidden references; runtime/reflection separate")
    return int(args.require_full and failed)


if __name__=="__main__":raise SystemExit(main())
