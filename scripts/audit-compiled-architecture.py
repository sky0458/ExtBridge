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
    def u4(self):return struct.unpack(">I",self.take(4))[0]


def inspect(path,alias_target=None,cli_target=None):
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
    access_flags=r.u2();this_class=r.u2()
    def utf(index):
        value=cp[index];assert value and value[0]==1,path;return value[1]
    def class_name(index):
        value=cp[index];assert value and value[0]==7,path;return utf(value[1])
    if alias_target is not None:
        assert class_name(r.u2())==alias_target,path
        assert r.u2()==0,"alias declares interface: "+str(path)
        assert r.u2()==0,"alias declares field: "+str(path)
        assert r.u2()==1,"alias declares extra method: "+str(path)
        method_flags=r.u2()
        assert method_flags&1 and utf(r.u2())=="<init>" and utf(r.u2())=="()V",path
        code_found=False
        for _ in range(r.u2()):
            attr=utf(r.u2());length=r.u4();data=r.take(length)
            if attr!="Code":continue
            c=ClassReader(data);c.u2();c.u2();code=c.take(c.u4())
            assert len(code)==5 and code[0]==0x2a and code[1]==0xb7 and code[4]==0xb1,path
            ref=cp[struct.unpack(">H",code[2:4])[0]]
            assert ref[0]==10 and class_name(ref[1])==alias_target,path
            descriptor=cp[ref[2]]
            assert utf(descriptor[1])=="<init>" and utf(descriptor[2])=="()V" and c.u2()==0,path
            code_found=True
        assert code_found,path

    if cli_target is not None:
        assert access_flags&0x11==0x11,path
        assert class_name(r.u2())=="java/lang/Object",path
        assert r.u2()==0 and r.u2()==0,"CLI entry declares interface/field: "+str(path)
        assert r.u2()==2,"CLI entry has extra method: "+str(path)
        seen=set()
        for _ in range(2):
            mf=r.u2();name=utf(r.u2());desc=utf(r.u2())
            assert name not in seen;seen.add(name)
            if name=="<init>":
                assert mf&0x0002 and desc=="()V",path
                opcode=0xb7;target="java/lang/Object";target_name="<init>";target_desc="()V"
            elif name=="main":
                assert mf&0x0009==0x0009 and desc=="([Ljava/lang/String;)V",path
                opcode=0xb8;target=cli_target;target_name="main";target_desc="([Ljava/lang/String;)V"
            else:raise AssertionError("Unexpected CLI method "+name)
            found=False
            for _ in range(r.u2()):
                attr=utf(r.u2());data=r.take(r.u4())
                if attr!="Code":continue
                c=ClassReader(data);c.u2();c.u2();code=c.take(c.u4())
                assert len(code)==5 and code[0]==0x2a and code[1]==opcode and code[4]==0xb1,path
                ref=cp[struct.unpack(">H",code[2:4])[0]]
                assert ref[0]==10 and class_name(ref[1])==target,path
                sig=cp[ref[2]]
                assert utf(sig[1])==target_name and utf(sig[2])==target_desc and c.u2()==0,path
                found=True
            assert found,path
        assert seen=={"<init>","main"},path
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
    return class_name(this_class),refs,access_flags


def outer(name):return name.split("$",1)[0]
def layer(name):return audit.symbol_layer(name.replace("/","."))


def fixture_tests():
    # Compile actual classfiles for each B04 forbidden/allowed edge. Tests do
    # not depend on fixture file names matching production owners.
    with tempfile.TemporaryDirectory(prefix="extbridge-bytecode-check-") as tmp:
        root=Path(tmp)
        definitions={
            "com.extbridge.daemon.repo.database.FixtureDb":("alpha","public class FixtureDb {}"),
            "com.extbridge.daemon.repo.manager.FixtureManager":("alpha","public class FixtureManager { public com.extbridge.daemon.repo.database.FixtureDb bad; }"),
            "com.extbridge.daemon.domain.FixtureDomain":("alpha","public class FixtureDomain { public com.extbridge.daemon.repo.manager.FixtureManager bad; }"),
            "com.extbridge.daemon.domain.FixtureBeta":("beta","public class FixtureBeta {}"),
            "com.extbridge.daemon.domain.FixtureAlpha":("alpha","public class FixtureAlpha { public com.extbridge.daemon.domain.FixtureBeta bad; }"),
            "com.extbridge.daemon.repo.FixtureContract":("alpha","public interface FixtureContract {}"),
            "com.extbridge.daemon.repo.FixtureConcrete":("alpha","public class FixtureConcrete {}"),
            "com.extbridge.daemon.repo.manager.FixtureAdapter":("alpha","public class FixtureAdapter implements com.extbridge.daemon.repo.FixtureContract {}"),
            "com.extbridge.daemon.domain.FixtureGoodDomain":("alpha","public class FixtureGoodDomain { public com.extbridge.daemon.repo.FixtureContract good; }"),
            "com.extbridge.daemon.domain.FixtureAlphaPeer":("alpha","public class FixtureAlphaPeer {}"),
            "com.extbridge.daemon.domain.FixtureAlphaGood":("alpha","public class FixtureAlphaGood { public com.extbridge.daemon.domain.FixtureAlphaPeer good; }"),
            "com.extbridge.daemon.repo.manager.FixtureOtherManager":("beta","public class FixtureOtherManager {}"),
            "com.extbridge.daemon.repo.manager.FixtureCrossManager":("alpha","public class FixtureCrossManager { public com.extbridge.daemon.repo.manager.FixtureOtherManager bad; }"),
            "com.extbridge.daemon.repo.manager.FixturePeerManager":("alpha","public class FixturePeerManager {}"),
            "com.extbridge.daemon.repo.manager.FixtureGoodManager":("alpha","public class FixtureGoodManager { public com.extbridge.daemon.repo.manager.FixturePeerManager good; }"),
        }
        alias_base="com.extbridge.helper.sky0458.controller.FixtureManifestEntry"
        alias_good="com.extbridge.helper.sky0458.FixtureThinEntry"
        alias_bad="com.extbridge.helper.sky0458.FixtureStatefulEntry"
        definitions.update({
            alias_base:("alpha","public class FixtureManifestEntry {}"),
            alias_good:("alpha","public class FixtureThinEntry extends "+alias_base+" {}"),
            alias_bad:("alpha","public class FixtureStatefulEntry extends "+alias_base+" { int hidden; }"),
        })

        cli_base="com.extbridge.daemon.app.FixtureCliBoot"
        cli_good="com.extbridge.daemon.FixtureThinCli"
        cli_bad="com.extbridge.daemon.FixtureStatefulCli"
        cli_wrong="com.extbridge.daemon.FixtureWrongCli"
        definitions.update({
            cli_base:("alpha","public final class FixtureCliBoot { public static void main(String[] a){} }"),
            cli_good:("alpha","public final class FixtureThinCli { private FixtureThinCli(){} public static void main(String[] a){"+cli_base+".main(a);} }"),
            cli_bad:("alpha","public final class FixtureStatefulCli { private FixtureStatefulCli(){} static int hidden; public static void main(String[] a){"+cli_base+".main(a);} }"),
            cli_wrong:("alpha","public final class FixtureWrongCli { private FixtureWrongCli(){} public static void main(String[] a){java.util.Arrays.toString(a);} }"),
        })
        java=[]
        for fqcn,(_,definition) in definitions.items():
            path=root/(fqcn.rsplit(".",1)[1]+".java")
            path.write_text("package "+fqcn.rsplit(".",1)[0]+"; "+definition)
            java.append(str(path))
        subprocess.run(["javac","--release","11","-d",str(root),*java],check=True,capture_output=True)
        inspect(root/(alias_good.replace(".","/")+".class"),alias_base.replace(".","/"))
        try:
            inspect(root/(alias_bad.replace(".","/")+".class"),alias_base.replace(".","/"))
        except AssertionError:pass
        else:raise AssertionError("Stateful manifest alias escaped compiled gate")
        print("PASS source + compiled manifest alias positive/negative shape fixture")
        inspect(root/(cli_good.replace(".","/")+".class"),cli_target=cli_base.replace(".","/"))
        for wrong in (cli_bad,cli_wrong):
            try:inspect(root/(wrong.replace(".","/")+".class"),cli_target=cli_base.replace(".","/"))
            except AssertionError:pass
            else:raise AssertionError("Stateful or wrong-target CLI alias escaped bytecode gate")
        print("PASS compiled CLI forwarding main positive/negative state and target fixtures")

        cases=[
            ("repo.manager.FixtureManager","repo.database.FixtureDb",False,"manager -> database"),
            ("domain.FixtureDomain","repo.manager.FixtureManager",False,"domain -> concrete manager"),
            ("domain.FixtureAlpha","domain.FixtureBeta",False,"independent same-layer feature"),
            ("repo.manager.FixtureCrossManager","repo.manager.FixtureOtherManager",False,"independent manager features"),
            ("domain.FixtureGoodDomain","repo.FixtureContract",True,"domain -> contract"),
            ("repo.manager.FixtureAdapter","repo.FixtureContract",True,"manager implements own contract"),
            ("domain.FixtureAlphaGood","domain.FixtureAlphaPeer",True,"same-feature domain collaboration"),
            ("repo.manager.FixtureGoodManager","repo.manager.FixturePeerManager",True,"same-feature manager collaboration"),
        ]
        concrete="com.extbridge.daemon.repo.FixtureConcrete"
        _,_,flags=inspect(root/(concrete.replace(".","/")+".class"))
        assert not (flags&0x0200) and not re.search(r'\binterface\s+FixtureConcrete',definitions[concrete][1])
        print("PASS B04 source + compiled negative: concrete class in contract package")
        for src,dest,expected,label in cases:
            sf="com.extbridge.daemon."+src;df="com.extbridge.daemon."+dest
            definition=definitions[sf][1]
            source=audit.lexical("package "+sf.rsplit(".",1)[0]+"; "+definition)
            assert df in audit.REF.findall(source), "source fixture target missing "+label
            source_allowed=audit.allowable(audit.layer_of(sf.rsplit(".",1)[0]),audit.layer_of(df.rsplit(".",1)[0]),definitions[sf][0],definitions[df][0])
            assert source_allowed==expected,"B04 source fixture escaped: "+label
            name,refs,flags=inspect(root/(sf.replace(".","/")+".class"))
            target=df.replace(".","/")
            assert target in refs,"class descriptor missing "+label
            allowed=audit.allowable(layer(name),layer(target),definitions[sf][0],definitions[df][0])
            assert allowed==expected,"B04 compiled fixture escaped: "+label
            print("PASS B04 source + compiled "+("positive: " if expected else "negative: ")+label)


def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("--require-full",action="store_true");args=p.parse_args()
    fixture_tests()
    groups=collections.Counter();legacy=set();debt=collections.defaultdict(set)
    generated_r=audit.generated_resources().replace(".","/")
    unowned=set()
    for build_name,root in ROOTS.items():
        files=sorted(root.rglob("*.class"))
        assert files,f"missing actual {build_name} classes: {root}"
        for path in files:
            name,refs,flags=inspect(path)
            if not PROJECT.match(name):continue
            alias=audit.manifest_aliases().get(name.replace("/","."))
            if alias:
                inspect(path,alias.replace(".","/"))
                print("MANIFEST COMPILED THIN ENTRY",name.replace("/","."),"->",alias)
            cli=audit.cli_aliases().get(name.replace("/","."))
            if cli:
                inspect(path,cli_target=cli.replace(".","/"))
                print("CLI COMPILED THIN ENTRY",name.replace("/","."),"->",cli)
            groups[build_name]+=1
            origin=layer(name)
            if origin=="legacy":
                legacy.add(outer(name));continue
            owner=audit.owner_of(name.replace("/","."))
            if not owner:unowned.add(outer(name))
            if origin=="repo.contract" and (flags&0x0200)==0:
                debt[outer(name)].add("repo.contract contains concrete non-interface classfile")
            for target in refs:
                if PLATFORM.match(target) and origin in ("domain","service","model","protocol"):
                    debt[outer(name)].add(origin+" -> Android: "+outer(target))
                if not PROJECT.match(target):continue
                if target==generated_r or target.startswith(generated_r+"$"):
                    if origin not in ("controller","app"):debt[outer(name)].add(origin+" -> Android R")
                    continue
                dest=layer(target)
                dest_owner=audit.owner_of(target.replace("/","."))
                if not audit.allowable(origin,dest,owner,dest_owner):
                    debt[outer(name)].add(f"{origin}[{owner}] -> {dest}[{dest_owner}]: "+outer(target))
    assert all(groups[k]>0 for k in ROOTS),"missing shipped project class group"
    for name in sorted(legacy):print("BYTECODE DEBT unclassified: "+name.replace("/","."))
    for name in sorted(unowned):print("BYTECODE DEBT missing owner: "+name.replace("/","."))
    for name,edges in sorted(debt.items()):
        for edge in sorted(edges):print("BYTECODE DEBT edge: "+name.replace("/",".")+": "+edge.replace("/","."))
    failed=bool(legacy or debt or unowned)
    print("COMPILED ARCHITECTURE "+("INCOMPLETE" if failed else "TYPE CHECK PASSED")+": "+
          ", ".join(f"{key}={value}" for key,value in sorted(groups.items()))+
          f"; {len(legacy)} unclassified outer classes, {len(unowned)} missing owners, {len(debt)} with forbidden edges; reflection/entrypoint checks separate")
    return int(args.require_full and failed)

if __name__=="__main__":raise SystemExit(main())
