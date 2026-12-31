#!/usr/bin/env python3
"""Inspect real pre-D8/R8 Java + Kotlin classfiles, not only source imports.

No runtime/hardware claim. --require-full fails for any legacy outer class or
forbidden bytecode constant-pool/type edge. Reflection and cross-feature same-layer
review remain separate. This is incremental reporting until migration is complete.
"""
import argparse
import collections
import re
import struct
import subprocess
import tempfile
from pathlib import Path
import importlib.util
import sys
sys.dont_write_bytecode=True

ROOT=Path(__file__).resolve().parents[1]
spec=importlib.util.spec_from_file_location("source_audit",ROOT/"scripts/audit-full-architecture.py")
audit=importlib.util.module_from_spec(spec);spec.loader.exec_module(audit)
ROOTS={
    "daemon":ROOT/"build/bridge_classes",
    "helper-java":ROOT/"helper/build/intermediates/javac/release/compileReleaseJavaWithJavac/classes",
    "helper-kotlin":ROOT/"helper/build/intermediates/built_in_kotlinc/release/compileReleaseKotlin/classes",
}
DESC=re.compile(r'L((?:com/extbridge|android|androidx)/[A-Za-z0-9_/$]+)(?:[;<])')
PROJECT=re.compile(r'^com/extbridge/(?:common|daemon|helper/sky0458)/')
PLATFORM=re.compile(r'^androidx?/')


class ClassReader:
    def __init__(self,data):
        self.data=data;self.pos=0
    def take(self,n):
        assert self.pos+n<=len(self.data),"truncated classfile"
        part=self.data[self.pos:self.pos+n];self.pos+=n;return part
    def u1(self):return self.take(1)[0]
    def u2(self):return struct.unpack(">H",self.take(2))[0]


def inspect(path):
    r=ClassReader(path.read_bytes())
    assert r.take(4)==b'\xca\xfe\xba\xbe',path
    r.take(4)
    n=r.u2();cp=[None]*n;i=1
    while i<n:
        tag=r.u1()
        if tag==1:
            # Modified UTF-8 is sufficient for ASCII JVM internal names/descriptors.
            cp[i]=(tag,r.take(r.u2()).decode("utf-8",errors="replace"))
        elif tag in (7,8,16,19,20):
            cp[i]=(tag,r.u2())
        elif tag in (9,10,11,12,17,18):
            cp[i]=(tag,r.u2(),r.u2())
        elif tag in (3,4):
            r.take(4);cp[i]=(tag,)
        elif tag in (5,6):
            r.take(8);cp[i]=(tag,);i+=1
        elif tag==15:
            cp[i]=(tag,r.u1(),r.u2())
        else:raise AssertionError(f"unknown classfile constant tag {tag}: {path}")
        i+=1
    r.u2();this_class=r.u2()
    def utf(index):
        value=cp[index];assert value and value[0]==1,path;return value[1]
    def class_name(index):
        value=cp[index];assert value and value[0]==7,path;return utf(value[1])
    refs=set()
    for item in cp[1:]:
        if item is None:continue
        if item[0]==7:
            name=utf(item[1])
            if name.startswith("["):refs.update(DESC.findall(name))
            else:refs.add(name)
        if item[0] in (12,16):
            refs.update(DESC.findall(utf(item[-1])))
        if item[0]==1:
            # Includes Signature/annotation descriptors and declared method/field
            # types. Deliberately does not treat arbitrary dotted string literals
            # as proof of reflection or dynamic module calls.
            refs.update(DESC.findall(item[1]))
    return class_name(this_class),refs


def outer(name):return name.split("$",1)[0]
def layer(name):return audit.layer_of(name.rsplit("/",1)[0].replace("/","."))


def negative_fixture():
    # Compile real classfiles, not mocked parser strings. A controller depending
    # on a repo field type (even unused by any method) must be seen.
    with tempfile.TemporaryDirectory(prefix="extbridge-bytecode-check-") as tmp:
        root=Path(tmp)
        repo=root/"FixtureRepo.java";controller=root/"FixtureController.java"
        repo.write_text("package com.extbridge.daemon.repo; public class FixtureRepo {}")
        controller.write_text("package com.extbridge.daemon.controller; public class FixtureController { public com.extbridge.daemon.repo.FixtureRepo bad; }")
        subprocess.run(["javac","--release","11","-d",str(root),str(repo),str(controller)],check=True,capture_output=True)
        name,refs=inspect(root/"com/extbridge/daemon/controller/FixtureController.class")
        target="com/extbridge/daemon/repo/FixtureRepo"
        assert target in refs and not audit.allowable(layer(name),layer(target)), "negative bytecode fixture escaped"
    print("PASS compiled architecture negative fixture")


def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("--require-full",action="store_true");args=p.parse_args()
    negative_fixture()
    groups=collections.Counter();legacy=set();debt=collections.defaultdict(set)
    generated_r=audit.generated_resources().replace(".","/")
    for build_name,root in ROOTS.items():
        files=sorted(root.rglob("*.class"))
        assert files,f"missing actual {build_name} classes: {root}"
        for path in files:
            name,refs=inspect(path)
            if not PROJECT.match(name):continue
            groups[build_name]+=1
            origin=layer(name)
            if origin=="legacy":
                legacy.add(outer(name));continue
            for target in refs:
                if PLATFORM.match(target) and origin in ("domain","service","model","protocol"):
                    debt[outer(name)].add(origin+" -> Android: "+outer(target))
                if not PROJECT.match(target):continue
                if target==generated_r or target.startswith(generated_r+"$"):
                    if origin not in ("controller","app"):debt[outer(name)].add(origin+" -> Android R")
                    continue
                dest=layer(target)
                if not audit.allowable(origin,dest):
                    debt[outer(name)].add(origin+" -> "+dest+": "+outer(target))
    assert all(groups[k]>0 for k in ROOTS),"missing shipped project class group"
    for name in sorted(legacy):print("BYTECODE DEBT unclassified: "+name.replace("/","."))
    for name,edges in sorted(debt.items()):
        for edge in sorted(edges):print("BYTECODE DEBT edge: "+name.replace("/",".")+": "+edge.replace("/","."))
    failed=bool(legacy or debt)
    print("COMPILED ARCHITECTURE "+("INCOMPLETE" if failed else "TYPE CHECK PASSED")+": "+
          ", ".join(f"{key}={value}" for key,value in sorted(groups.items()))+
          f"; {len(legacy)} unclassified outer classes, {len(debt)} with forbidden edges; reflection/same-layer component checks separate")
    return int(args.require_full and failed)

if __name__=="__main__":raise SystemExit(main())
