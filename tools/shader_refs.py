#!/usr/bin/env python3
"""Every shader the mod names must be there: a missing one stops the game as it starts, and nothing but the game itself would say so (the build does not look)."""
import glob
import json
import os
import re
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main")
A = os.path.join(ROOT, "resources", "assets", "arcanes_oublies")


def main():
    bad = []
    for kind in ("core", "program"):
        for p in glob.glob(os.path.join(A, "shaders", kind, "*.json")):
            with open(p, encoding="utf-8") as f:
                d = json.load(f)
            for key, ext in (("vertex", "vsh"), ("fragment", "fsh")):
                name = d.get(key, "")
                if name.startswith("arcanes_oublies:") and not os.path.exists(os.path.join(A, "shaders", kind, name.split(":")[1] + "." + ext)):
                    bad.append(f"{os.path.relpath(p, A)} wants {name}.{ext}")
    for p in glob.glob(os.path.join(A, "shaders", "post", "*.json")):
        with open(p, encoding="utf-8") as f:
            for q in json.load(f).get("passes", []):
                name = q.get("name", "")
                if name.startswith("arcanes_oublies:") and not os.path.exists(os.path.join(A, "shaders", "program", name.split(":")[1] + ".json")):
                    bad.append(f"{os.path.relpath(p, A)} wants {name}")
    for p in glob.glob(os.path.join(ROOT, "java", "**", "*.java"), recursive=True):
        with open(p, encoding="utf-8") as f:
            s = f.read()
        for name in re.findall(r'new ShaderInstance\([^;]*?ArcanesOublies\.id\("([\w/]+)"\)', s):
            if not os.path.exists(os.path.join(A, "shaders", "core", name + ".json")):
                bad.append(f"{os.path.basename(p)} wants shaders/core/{name}.json")
    print("\n".join(bad) if bad else "shaders: every one named is there")
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
