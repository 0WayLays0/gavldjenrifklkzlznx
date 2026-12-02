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
echo "=== 21.17 DETAILS (the compile version): where the moved APIs are"
cd "$W"
echo "--- classes named like a preset, registry or event under yesman/epicfight/api and registry"
(cd new && find yesman/epicfight/api yesman/epicfight/registry yesman/epicfight/world/capabilities/item -name "*.class" ! -name '*$[0-9]*' | grep -iE "preset|registr|event|ex_cap|moveset|builder" | sed 's/\.class$//' | sort | head -150)
for c in yesman.epicfight.registry.EpicFightRegistries yesman.epicfight.world.capabilities.item.WeaponCapabilityPresets \
         'yesman.epicfight.world.capabilities.item.CapabilityItem$Builder' 'yesman.epicfight.world.capabilities.item.WeaponCapability$Builder' \
         yesman.epicfight.skill.SkillBuilder 'yesman.epicfight.skill.weaponinnate.SimpleWeaponInnateSkill$Builder' \
         'yesman.epicfight.skill.weaponinnate.WeaponInnateSkill$Builder' yesman.epicfight.registry.entries.EpicFightSkills \
         'yesman.epicfight.api.animation.property.AnimationEvent$InTimeEvent' 'yesman.epicfight.api.animation.property.AnimationEvent$E0' \
         'yesman.epicfight.world.capabilities.item.CapabilityItem$Styles' 'yesman.epicfight.world.capabilities.item.CapabilityItem$WeaponCategories' \
         yesman.epicfight.api.animation.LivingMotions yesman.epicfight.model.armature.HumanoidArmature yesman.epicfight.api.collider.MultiOBBCollider \
         yesman.epicfight.api.utils.math.ValueModifier yesman.epicfight.world.damagesource.StunType; do
  echo "--- javap $c"; javap -public -classpath new.jar "$c" 2>&1 | grep -v "^Compiled" | head -80
done
for c in $(cd new && find yesman/epicfight -name "*.class" | grep -iE "PresetRegistr|WeaponCapabilityPreset.*Event|RegisterWeapon|SkillRegistr" | sed 's/\.class$//; s|/|.|g' | head -8); do
  echo "--- javap $c"; javap -public -classpath new.jar "$c" 2>&1 | grep -v "^Compiled" | head -40
done
echo "--- how 21.17 registers its own weapon presets (calls in WeaponCapabilityPresets)"
javap -c -p -classpath new.jar yesman.epicfight.world.capabilities.item.WeaponCapabilityPresets 2>/dev/null | grep -E "invoke|putstatic|ldc " | head -80
echo "--- who calls registerPreset"
for f in $(cd new && grep -rl "registerPreset" --include=*.class yesman | head -10); do echo "$f"; done
echo "--- how 21.17 builds sweeping_edge (EpicFightSkills)"
javap -c -p -classpath new.jar yesman.epicfight.registry.entries.EpicFightSkills 2>/dev/null | grep -E "invoke|getstatic|ldc " | grep -n -m1 -B2 -A30 "SWEEPING_EDGE\b" | head -40
javap -c -p -classpath new.jar yesman.epicfight.registry.entries.EpicFightSkills 2>/dev/null | grep -E "createSimpleWeaponInnateBuilder" -A26 | head -40
echo "--- 21.17 skill_parameters files and an item capability json"
(cd new && ls data/epicfight/skill_parameters | head -5; find data -path "*capabilities*" -name "*.json" | head -5; f=$(find data -path "*capabilities/weapons*" -name "*.json" | head -1); [ -n "$f" ] && head -c 800 "$f")
echo "=== 21.17 ROUND 2"
cd "$W"
for c in yesman.epicfight.api.event.EpicFightEventHooks 'yesman.epicfight.api.event.EpicFightEventHooks$Registry' yesman.epicfight.api.event.EventHook \
         yesman.epicfight.api.event.Event yesman.epicfight.world.capabilities.item.WeaponCapability yesman.epicfight.world.capabilities.item.CapabilityItem \
         yesman.epicfight.particle.HitParticleType yesman.epicfight.particle.EpicFightParticles yesman.epicfight.gameasset.EpicFightSounds \
         yesman.epicfight.registry.entries.EpicFightParticles yesman.epicfight.registry.entries.EpicFightSounds \
         'yesman.epicfight.api.animation.property.AnimationProperty$AttackPhaseProperty' 'yesman.epicfight.api.animation.property.AnimationProperty$ActionAnimationProperty' \
         'yesman.epicfight.api.animation.property.AnimationProperty$AttackAnimationProperty' yesman.epicfight.gameasset.Armatures 'yesman.epicfight.gameasset.Armatures$ArmatureAccessor' \
         yesman.epicfight.api.animation.types.StaticAnimation yesman.epicfight.api.animation.types.MovementAnimation yesman.epicfight.world.damagesource.ExtraDamageInstance \
         yesman.epicfight.world.damagesource.EpicFightDamageTypeTags yesman.epicfight.registry.entries.EpicFightItemCapabilityPresets yesman.epicfight.registry.deferred.ItemPresetRegister \
         'yesman.epicfight.skill.Skill$Resource' 'yesman.epicfight.skill.Skill$ActivateType' yesman.epicfight.skill.SkillCategories; do
  echo "--- javap $c"; javap -public -classpath new.jar "$c" 2>&1 | grep -v "^Compiled" | head -70
done
echo "--- Animations fields for holding, walking, running"
javap -public -classpath new.jar yesman.epicfight.gameasset.Animations 2>/dev/null | grep -oE "[A-Z_0-9]+;" | tr -d ';' | grep -E "HOLD|WALK|RUN|IDLE|DUAL|LONGSWORD|SNEAK|KNEEL|SWIM|FLOAT|JUMP|FALL" | tr '\n' ' '
echo
echo "--- how 21.17 registers its own presets (EpicFightItemCapabilityPresets, calls)"
javap -c -p -classpath new.jar yesman.epicfight.registry.entries.EpicFightItemCapabilityPresets 2>/dev/null | grep -E "invoke|getstatic|putstatic|ldc " | head -60
echo "--- how the 21.17 mod listens to its own hook events (any registerEvent call site)"
for f in $(cd new && grep -rl "registerEvent" --include=*.class yesman/epicfight/main yesman/epicfight/world/capabilities 2>/dev/null | head -4); do
  c=$(echo "$f" | sed 's/\.class$//; s|/|.|g'); echo "## $c"; javap -c -p -classpath new.jar "$c" 2>/dev/null | grep -B3 "registerEvent" | grep -E "getstatic|invoke" | head -12
done
echo "--- item skin and trail data files in 21.17"
(cd new && f=$(ls assets/epicfight/item_skins | head -1); cat "assets/epicfight/item_skins/$f"; echo; ls assets/epicfight/animmodels/animations/biped/combat/data | head -3; cat assets/epicfight/animmodels/animations/biped/combat/data/tachi_auto3.json 2>/dev/null | head -c 400)
echo "=== 21.17 ROUND 3: how its renderers take other mods' layers (the Rings' forearm rings)"
cd "$W"
for c in yesman.epicfight.client.renderer.patched.entity.PatchedLivingEntityRenderer yesman.epicfight.client.renderer.patched.entity.PatchedEntityRenderer \
         yesman.epicfight.client.renderer.patched.entity.PPlayerRenderer yesman.epicfight.client.renderer.patched.entity.PHumanoidRenderer \
         yesman.epicfight.client.renderer.patched.layer.PatchedLayer yesman.epicfight.client.renderer.patched.layer.RenderOriginalModelLayer \
         'yesman.epicfight.api.client.event.types.registry.RegisterPatchedRenderersEvent$ModifyEntity' \
         'yesman.epicfight.api.client.event.types.registry.RegisterPatchedRenderersEvent$AddEntity' \
         'yesman.epicfight.api.client.event.EpicFightClientEventHooks$Registry' 'yesman.epicfight.api.client.event.EpicFightClientEventHooks$Render' \
         yesman.epicfight.client.events.engine.RenderEngine; do
  echo "--- javap -p $c"; javap -p -classpath new.jar "$c" 2>&1 | grep -v "^Compiled" | head -120
done
echo "--- PatchedLivingEntityRenderer: initLayerLast, renderLayer, addPatchedLayer, render (code)"
javap -c -p -classpath new.jar yesman.epicfight.client.renderer.patched.entity.PatchedLivingEntityRenderer 2>/dev/null \
  | awk '/^  [a-z].*(initLayerLast|renderLayer|addPatchedLayer|addCustomLayer|public void render\()/{on=1} on{print} /^$/{on=0}' \
  | grep -vE "^ +[0-9]+: (aload|astore|iload|istore|fload|fstore|dup|pop|iconst|return)" | head -260
echo "--- RenderOriginalModelLayer (code)"
javap -c -p -classpath new.jar yesman.epicfight.client.renderer.patched.layer.RenderOriginalModelLayer 2>/dev/null | grep -E "invoke|getfield|ldc|new " | head -60
echo "--- who fires the renderers' modify hook, and who calls initLayerLast"
for f in $(cd new && grep -rlE 'ModifyEntity|initLayerLast|RenderOriginalModelLayer' --include=*.class yesman | grep -v 'RenderOriginalModelLayer.class' | head -12); do
  c=$(echo "$f" | sed 's/\.class$//; s|/|.|g'); echo "## $c"
  javap -c -p -classpath new.jar "$c" 2>/dev/null | awk '/^  [a-z].*\(/{m=$0} /ModifyEntity|initLayerLast|RenderOriginalModelLayer|PLAYER|playerRenderers|PlayerSkin/{print m " >> " $0}' | head -40
done
echo "--- RenderEngine: the player's renderer (getEntityRenderer and what builds the player renderers)"
javap -c -p -classpath new.jar yesman.epicfight.client.events.engine.RenderEngine 2>/dev/null \
  | awk '/^  [a-z].*(getEntityRenderer|reload|registerRenderer|ModifyEntity|lambda\$.*PLAYER|PlayerRenderer)/{on=1} on{print} /^$/{on=0}' \
  | grep -E "^  [a-z]|invoke|getstatic|getfield|instanceof|checkcast|ldc" | head -160
echo "=== 21.17 ROUND 4: the first-person body and the cameras (a player's size, /taille)"
cd "$W"
echo "--- javap -p FirstPersonRenderer"
javap -p -classpath new.jar yesman.epicfight.client.renderer.FirstPersonRenderer 2>&1 | grep -v "^Compiled" | head -40
echo "--- FirstPersonRenderer.render (code)"
javap -c -p -classpath new.jar yesman.epicfight.client.renderer.FirstPersonRenderer 2>/dev/null \
  | awk '/^  public void render\(net.minecraft.client.player.LocalPlayer/{on=1} on{print} /^$/{on=0}' \
  | grep -E "invoke|ldc|getfield|getstatic|lookupswitch|fconst|translate|scale" | head -200
echo "--- RenderEngine: the first-person hand and the camera (code)"
javap -c -p -classpath new.jar yesman.epicfight.client.events.engine.RenderEngine 2>/dev/null \
  | awk '/^  private void epicfight\$(renderHand|computeCameraAngles)/{on=1} on{print} /^$/{on=0}' \
  | grep -E "^  [a-z]|invoke|getstatic|getfield|ldc" | head -120
echo "--- camera classes"
for f in $(cd new && find yesman/epicfight/client -name "*.class" | grep -iE "camera" | grep -v '\$[0-9]' | head -12); do
  c=$(echo "$f" | sed 's/\.class$//; s|/|.|g'); echo "## $c"; javap -p -classpath new.jar "$c" 2>/dev/null | grep -v "^Compiled" | head -40
  javap -c -p -classpath new.jar "$c" 2>/dev/null | grep -E "getEyeHeight|eyeHeight|getScale|getBbHeight|ldc +#[0-9]+ +// float" | head -20
done
echo "=== ROUND 5: Custom NPCs (an NPC's skin layers under Epic Fight): what shows and hides the second layer"
cd "$W"
CN_VER=$(grep -m1 '^customnpcs_version=' "${GITHUB_WORKSPACE:-.}/gradle.properties" 2>/dev/null | cut -d= -f2)
[ -n "$CN_VER" ] || CN_VER="NeoForge-1.21.1.20241226"
echo "Custom NPCs $CN_VER"
curl -sfL -H "User-Agent: arcanes-oublies-ci" \
  "https://api.modrinth.com/maven/maven/modrinth/customnpcs-unofficial/$CN_VER/customnpcs-unofficial-$CN_VER.jar" -o cnpc.jar \
  || echo "could not fetch Custom NPCs $CN_VER"
if [ -s cnpc.jar ]; then
  mkdir -p cnpc && (cd cnpc && unzip -q -o ../cnpc.jar)
  echo "--- client renderer and model classes"
  (cd cnpc && find . -name "*.class" | grep -i "client" | grep -iE "render|model" | grep -v '\$[0-9]' | sed 's|^\./||' | sort | head -160)
  echo "--- where the second layer (jacket, sleeves, pants, hat) or a part's visibility is set"
  for f in $(cd cnpc && grep -rlaE 'jacket|leftSleeve|rightPants|PlayerModelPart|isModelPartShown' --include=*.class . | sed 's|^\./||' | head -40); do
    c=$(echo "$f" | sed 's/\.class$//; s|/|.|g'); echo "## $c"
    javap -c -p -classpath cnpc.jar "$c" 2>/dev/null \
      | awk '/^  [a-zA-Z].*\(/{m=$0} /\.(hat|jacket|leftSleeve|rightSleeve|leftPants|rightPants|head|body|leftArm|rightArm|leftLeg|rightLeg):L|\.visible:Z|\.skipDraw:Z|PlayerModelPart|isModelPartShown|setModelProperties|setAllVisible|Wear|wear/{print m " >> " $0}' \
      | head -80
  done
  echo "--- renderers that set a part's visibility (any part)"
  for f in $(cd cnpc && grep -rlaE 'visible' --include=*.class . | grep -iE "client.*render" | sed 's|^\./||' | head -30); do
    c=$(echo "$f" | sed 's/\.class$//; s|/|.|g')
    out=$(javap -c -p -classpath cnpc.jar "$c" 2>/dev/null | awk '/^  [a-zA-Z].*\(/{m=$0} /putfield.*\.visible:Z/{print m " >> " $0}' | head -30)
    [ -n "$out" ] && { echo "## $c"; echo "$out"; }
  done
  echo "--- the model data's fields and methods (bodywear, layers)"
  for f in $(cd cnpc && find . -name "ModelData*.class" -o -name "ModelPartData*.class" -o -name "ModelPartConfig*.class" | sed 's|^\./||' | head -8); do
    c=$(echo "$f" | sed 's/\.class$//; s|/|.|g'); echo "## $c"; javap -p -classpath cnpc.jar "$c" 2>/dev/null | grep -v "^Compiled" | head -90
  done
  echo "--- the NPC renderers' and models' members"
  for f in $(cd cnpc && find . -name "*.class" | grep -iE "client" | grep -E "/(RenderNPCInterface|RenderCustomNpc|RenderNPCHumanMale|ModelPlayerAlt|ModelBipedAlt|ModelNpcAlt|ModelNPCAlt|ModelPlayer)[^/]*\.class$" | grep -v '\$[0-9]' | sed 's|^\./||' | head -10); do
    c=$(echo "$f" | sed 's/\.class$//; s|/|.|g'); echo "## $c"; javap -p -classpath cnpc.jar "$c" 2>/dev/null | grep -v "^Compiled" | head -70
  done
  echo "--- ROUND 5b: RenderCustomNpc.hideParts and render (full code)"
  javap -c -p -classpath cnpc.jar noppes.npcs.client.renderer.RenderCustomNpc 2>/dev/null \
    | awk '/^  (void hideParts|public void render\(T, float)/{on=1} on{print} /^$/{on=0}' \
    | grep -vE "^ +[0-9]+: (aload|astore|iload|istore|fload|fstore|dup|pop)( |$)" | head -260
  echo "--- the body parts one can hide"
  for f in $(cd cnpc && find . -name "BodyPart*.class" -o -name "EnumParts*.class" | sed 's|^\./||' | head -4); do
    c=$(echo "$f" | sed 's/\.class$//; s|/|.|g'); echo "## $c"; javap -p -classpath cnpc.jar "$c" 2>/dev/null | grep -v "^Compiled" | head -40
  done
  echo "--- the client layers, and the headwear layer's code"
  (cd cnpc && find . -path "*client/layer*" -name "*.class" | sed 's|^\./||' | sort | head -40)
  for c in noppes.npcs.client.layer.LayerHeadwear noppes.npcs.client.layer.LayerPreRender; do
    echo "## $c"; javap -c -p -classpath cnpc.jar "$c" 2>/dev/null | grep -E "^  [a-zA-Z]|invoke|getfield|putfield|getstatic|instanceof" | head -70
  done
fi
echo "=== DONE"
