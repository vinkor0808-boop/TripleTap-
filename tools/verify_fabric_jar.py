#!/usr/bin/env python3
from __future__ import annotations
import json,sys,zipfile
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
def prop(name):
    for line in (ROOT/"gradle.properties").read_text(encoding="utf-8").splitlines():
        line=line.strip()
        if line.startswith(name+"="): return line.split("=",1)[1].strip()
    raise SystemExit(f"Missing Gradle property: {name}")
def main():
    libs=Path(sys.argv[1]) if len(sys.argv)>1 else ROOT/"build"/"libs"
    version,base=prop("mod_version"),prop("archives_base_name")
    jar=libs/f"{base}-{version}.jar"
    if not jar.is_file():
        found=sorted(p.name for p in libs.glob("*.jar")) if libs.exists() else []
        raise SystemExit(f"Missing remapped production JAR {jar.name}; found: {found}")
    with zipfile.ZipFile(jar) as archive:
        bad=archive.testzip()
        if bad: raise SystemExit(f"Corrupt JAR entry: {bad}")
        names=set(archive.namelist())
        if "fabric.mod.json" not in names: raise SystemExit("fabric.mod.json is missing")
        meta=json.loads(archive.read("fabric.mod.json"))
        if meta.get("id")!="tripletap" or meta.get("version")!=version: raise SystemExit("Unexpected mod id/version")
        for mixin in meta.get("mixins",[]):
            if mixin not in names: raise SystemExit(f"Mixin config missing: {mixin}")
            cfg=json.loads(archive.read(mixin));pkg=cfg.get("package","")
            for entry in cfg.get("client",[]):
                path="/".join(filter(None,[pkg.replace(".","/"),entry+".class"]))
                if path not in names: raise SystemExit(f"Mixin class missing: {path}")
        if any(n.endswith(".java") for n in names): raise SystemExit("Source files unexpectedly packaged")
    print(f"PASS: verified remapped Fabric JAR: {jar} ({jar.stat().st_size} bytes)")
    return 0
if __name__=="__main__": raise SystemExit(main())
