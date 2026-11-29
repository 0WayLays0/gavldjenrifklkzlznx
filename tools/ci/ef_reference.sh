#!/usr/bin/env bash
# Prints what the Epic Fight movesets are written against: how Epic Fight's animation files are laid out (one short
# excerpt, for the format only), the biped armature's joints, and the signatures of the classes the mod calls. Run by
# .github/workflows/ef-reference.yml, after Gradle has fetched Epic Fight.
set -u
JAR=$(find ~/.gradle/caches/modules-2 -name "epic-fight-*.jar" ! -name "*sources*" | head -1)
echo "JAR=$JAR"
[ -n "$JAR" ] || exit 1
W=$(mktemp -d)
cd "$W" && unzip -q -o "$JAR"
echo "=== ARMATURES"; find . -path "*armatures*" -name "*.json" | head -20
echo "=== BIPED ARMATURE (structure: joints and their bind transforms)"
f=$(find . -path "*armatures*" -name "biped*.json" | head -1); echo "$f"; python3 - "$f" <<'PY'
import json, sys
d = json.load(open(sys.argv[1]))
def show(o, depth=0, key=""):
    if isinstance(o, dict):
        for k, v in o.items():
            if isinstance(v, (dict, list)):
                print("  " * depth + f"{k}:")
                show(v, depth + 1, k)
            else:
                print("  " * depth + f"{k}: {v}")
    elif isinstance(o, list):
        if o and all(isinstance(x, (int, float)) for x in o):
            print("  " * depth + str(o[:20]) + (" ..." if len(o) > 20 else ""))
        else:
            for i, x in enumerate(o[:40]):
                print("  " * depth + f"[{i}]")
                show(x, depth + 1)
print(list(d.keys()))
show(d.get("armature", d))
PY
echo "=== ANIMATION FILES (names only)"; find . -path "*animations/biped*" -name "*.json" | sed 's|^\./||' | head -150
echo "=== ONE ANIMATION FILE, FORMAT ONLY (keys, sizes, first values)"
a=$(find . -path "*animations/biped*" -name "*.json" | grep -i "auto1" | head -1); echo "$a"; python3 - "$a" <<'PY'
import json, sys
d = json.load(open(sys.argv[1]))
print("top keys:", list(d.keys()))
for k, v in d.items():
    if isinstance(v, list):
        print(k, "list of", len(v))
        for e in v[:3]:
            if isinstance(e, dict):
                print("  entry keys:", list(e.keys()))
                for kk, vv in e.items():
                    if isinstance(vv, list):
                        print("   ", kk, "len", len(vv), "first:", json.dumps(vv[0])[:300] if vv else None)
                    else:
                        print("   ", kk, "=", vv)
        print("  joint names:", [e.get("name") for e in v if isinstance(e, dict)])
    else:
        print(k, "=", json.dumps(v)[:400])
PY
echo "=== CLASSES"
unzip -l "$JAR" | awk '{print $4}' | grep -E "^yesman/epicfight/(api/animation/(AnimationManager|types/(StaticAnimation|AttackAnimation|BasicAttackAnimation|DashAttackAnimation|AirSlashAnimation|ActionAnimation|MainFrameAnimation))|api/animation/property/AnimationProperty|api/animation/property/AnimationEvent|world/capabilities/item/(WeaponCapability|CapabilityItem|WeaponCategory|Style|WeaponCapabilityPresets)|api/forgeevent/|skill/(Skill|SkillCategories|SkillSlots|weaponinnate/WeaponInnateSkill|SkillBuilder)|gameasset/(Animations|ColliderPreset|Armatures|EpicFightSkills|EpicFightSounds)|api/collider/|api/data/reloader/ItemCapabilityReloadListener|api/animation/AnimationClip|api/asset/)" | grep -v '\$[0-9]' | head -120
CP="$JAR"
for c in yesman.epicfight.api.animation.AnimationManager 'yesman.epicfight.api.animation.AnimationManager$AnimationRegistryEvent' 'yesman.epicfight.api.animation.AnimationManager$AnimationBuilder' \
         'yesman.epicfight.api.animation.AnimationManager$AnimationAccessor' yesman.epicfight.api.animation.types.BasicAttackAnimation yesman.epicfight.api.animation.types.AttackAnimation \
         'yesman.epicfight.api.animation.types.AttackAnimation$Phase' yesman.epicfight.api.animation.types.DashAttackAnimation yesman.epicfight.api.animation.types.AirSlashAnimation \
         yesman.epicfight.api.animation.types.StaticAnimation yesman.epicfight.api.animation.types.ActionAnimation \
         yesman.epicfight.world.capabilities.item.WeaponCapability 'yesman.epicfight.world.capabilities.item.WeaponCapability$Builder' \
         'yesman.epicfight.world.capabilities.item.CapabilityItem$Builder' 'yesman.epicfight.world.capabilities.item.CapabilityItem$Styles' \
         'yesman.epicfight.world.capabilities.item.CapabilityItem$WeaponCategories' yesman.epicfight.api.forgeevent.WeaponCapabilityPresetRegistryEvent \
         yesman.epicfight.gameasset.ColliderPreset yesman.epicfight.gameasset.Armatures yesman.epicfight.api.animation.property.AnimationProperty \
         'yesman.epicfight.api.animation.property.AnimationProperty$AttackPhaseProperty' 'yesman.epicfight.api.animation.property.AnimationProperty$AttackAnimationProperty' \
         'yesman.epicfight.api.animation.property.AnimationProperty$StaticAnimationProperty' 'yesman.epicfight.api.animation.property.AnimationProperty$ActionAnimationProperty' \
         yesman.epicfight.api.animation.property.AnimationEvent 'yesman.epicfight.api.animation.property.AnimationEvent$InTimeEvent' \
         'yesman.epicfight.api.animation.property.AnimationEvent$Side' yesman.epicfight.skill.weaponinnate.WeaponInnateSkill yesman.epicfight.skill.Skill \
         'yesman.epicfight.skill.Skill$Builder' yesman.epicfight.skill.SkillCategories yesman.epicfight.gameasset.EpicFightSkills; do
  echo "=== javap $c"; javap -classpath "$CP" -public "$c" 2>&1 | head -90
done
echo "=== HOW A STOCK COMBO IS BUILT (bytecode around SWORD_AUTO1, calls only)"
javap -classpath "$CP" -c -p yesman.epicfight.gameasset.Animations 2>/dev/null | grep -n "sword_auto1" | head -5
javap -classpath "$CP" -c -p yesman.epicfight.gameasset.Animations 2>/dev/null | grep -E "invoke|ldc " | grep -n -m1 -A60 "sword_auto1" | head -70
echo "=== HOW A STOCK WEAPON IS BUILT (WeaponCapabilityPresets, calls only)"
javap -classpath "$CP" -c -p yesman.epicfight.world.capabilities.item.WeaponCapabilityPresets 2>/dev/null | grep -E "invoke|ldc |getstatic" | head -120
echo "=== WEAPON CAPABILITY DATA FILES"; find . -path "*capabilities*" -name "*.json" | head -20
c=$(find . -path "*capabilities/weapons*" -name "*.json" | head -1); [ -n "$c" ] && head -c 1500 "$c"
echo; echo "=== DONE"
