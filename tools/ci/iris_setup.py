#!/usr/bin/env python3
"""Puts Iris, the Sodium it asks for and one shader pack into run/, for the CI job that looks at the mod under shader packs (.github/workflows/iris.yml). Nothing of theirs is kept in the repository.

    python3 tools/ci/iris_setup.py <pack's name on Modrinth, or none>
"""
import json
import os
import sys
import urllib.parse
import urllib.request

API = "https://api.modrinth.com/v2/"
AGENT = {"User-Agent": "mod-compatibility-check"}
GAME = "1.21.1"


def ask(path, **query):
    url = API + path + ("?" + urllib.parse.urlencode({k: json.dumps(v) for k, v in query.items()}) if query else "")
    with urllib.request.urlopen(urllib.request.Request(url, headers=AGENT), timeout=60) as r:
        return json.load(r)


def fetch(version, folder):
    f = next((f for f in version["files"] if f["primary"]), version["files"][0])
    os.makedirs(folder, exist_ok=True)
    out = os.path.join(folder, os.path.basename(f["filename"]))
    with urllib.request.urlopen(urllib.request.Request(f["url"], headers=AGENT), timeout=180) as r, open(out, "wb") as w:
        w.write(r.read())
    print("%s -> %s" % (version["version_number"], out))
    return os.path.basename(out)


def main():
    iris = ask("project/iris/version", loaders=["neoforge"], game_versions=[GAME])
    iris = next((v for v in iris if v["version_type"] == "release"), iris[0])
    fetch(iris, "run/mods")
    sodium = ask("project/sodium")["id"]
    asked = next((d["version_id"] for d in iris["dependencies"] if d["project_id"] == sodium and d["version_id"]), None)
    fetch(ask("version/" + asked) if asked else ask("project/sodium/version", loaders=["neoforge"], game_versions=[GAME])[0], "run/mods")
    pack = ""
    if sys.argv[1] != "none":
        packs = ask("project/%s/version" % sys.argv[1], loaders=["iris"])
        pack = fetch(next((v for v in packs if GAME in v["game_versions"]), packs[0]), "run/shaderpacks")
    os.makedirs("run/config", exist_ok=True)
    with open("run/config/iris.properties", "w") as f:
        f.write("enableShaders=%s\nshaderPack=%s\ndisableUpdateMessage=true\nmaxShadowRenderDistance=4\n" % ("true" if pack else "false", pack))


main()
