#!/usr/bin/env bash
# Compares the Epic Fight versions the movesets must work with: the one the mod compiles against (gradle.properties)
# and the one players use (21.12.1). Prints, for the packages the mod calls, the public members found in only one of
# the two jars, so that only what both share is used. Run by .github/workflows/ef-reference.yml.
set -u
W=$(mktemp -d)
cd "$W"
curl -sfL -H "User-Agent: arcanes-oublies-ci" \
  'https://api.modrinth.com/v2/project/epic-fight/version?loaders=%5B%22neoforge%22%5D&game_versions=%5B%221.21.1%22%5D' -o versions.json || exit 1
python3 - <<'PY'
import json
vs = json.load(open("versions.json"))
print("=== EPIC FIGHT VERSIONS FOR NEOFORGE 1.21.1 (newest first)")
for v in vs[:40]:
    print(v["version_number"], v["date_published"][:10], v.get("version_type"))
want = {"old": "21.12.1", "new": "21.17.3.1"}
with open("urls.txt", "w") as out:
    for tag, prefix in want.items():
        hit = next((v for v in vs if v["version_number"].startswith(prefix)), None)
        if hit is None:
            print("no version", prefix)
            continue
        f = next((f for f in hit["files"] if f.get("primary")), hit["files"][0])
        print(tag, hit["version_number"], f["filename"])
        out.write(f"{tag} {f['url']}\n")
PY
while read -r tag url; do
  curl -sfL "$url" -o "$tag.jar" && mkdir -p "$tag" && (cd "$tag" && unzip -q -o "../$tag.jar")
done < urls.txt
[ -f old.jar ] && [ -f new.jar ] || { echo "could not fetch both jars"; exit 1; }
PKGS="yesman/epicfight/api/animation yesman/epicfight/api/animation/types yesman/epicfight/api/animation/property
yesman/epicfight/api/asset yesman/epicfight/api/collider yesman/epicfight/api/neoevent yesman/epicfight/api/utils
yesman/epicfight/world/capabilities/item yesman/epicfight/world/capabilities/entitypatch
yesman/epicfight/world/capabilities/entitypatch/player yesman/epicfight/world/damagesource yesman/epicfight/skill
yesman/epicfight/skill/weaponinnate yesman/epicfight/gameasset yesman/epicfight/registry yesman/epicfight/particle
yesman/epicfight/api/model yesman/epicfight/model/armature"
for tag in old new; do
  : > "$tag.txt"
  for p in $PKGS; do
    [ -d "$tag/$p" ] || { echo "PACKAGE-MISSING $p" >> "$tag.txt"; continue; }
    cls=$(find "$tag/$p" -maxdepth 1 -name "*.class" ! -name '*$[0-9]*' | sed "s|^$tag/||; s|\.class$||; s|/|.|g" | sort)
    [ -n "$cls" ] || continue
    # shellcheck disable=SC2086
    javap -public -classpath "$tag.jar" $cls >> "$tag.txt" 2>&1
  done
done
python3 - <<'PY'
import re
def members(path):
    out, cls = set(), None
    for line in open(path, encoding="utf-8", errors="replace"):
        line = line.rstrip()
        if line.startswith("PACKAGE-MISSING"):
            out.add(line)
            continue
        if line.startswith("Compiled from") or not line.strip():
            continue
        if line.endswith("{") and not line.startswith(" "):
            cls = re.sub(r"\s+extends .*| implements .*", "", line[:-1]).strip()
            out.add(cls + " :: <declaration> " + line[:-1].strip())
            continue
        if line == "}":
            cls = None
            continue
        if cls:
            out.add(cls + " :: " + line.strip())
    return out
old, new = members("old.txt"), members("new.txt")
print("=== MEMBERS ONLY IN 21.12.1 (gone or changed in the compile version)")
for m in sorted(old - new):
    print("- " + m)
print("=== MEMBERS ONLY IN THE COMPILE VERSION (new or changed since 21.12.1)")
for m in sorted(new - old):
    print("+ " + m)
print("=== COUNTS", len(old), len(new), "shared", len(old & new))
PY
echo "=== ANIMATION FILE PATHS DIFFER?"
diff <(cd old && find assets/epicfight/animmodels -type f | sort) <(cd new && find assets/epicfight/animmodels -type f | sort) | head -40
echo "=== ARMATURE SAME?"
cmp old/assets/epicfight/animmodels/entity/biped.json new/assets/epicfight/animmodels/entity/biped.json && echo "biped.json identical"
echo "=== DONE"
