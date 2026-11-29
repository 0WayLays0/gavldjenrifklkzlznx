package com.waylays.arcanes.compat.epicfight;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import yesman.epicfight.api.animation.property.AnimationProperty;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillBuilder;
import yesman.epicfight.skill.weaponinnate.SimpleWeaponInnateSkill;
import yesman.epicfight.world.damagesource.StunType;

import java.lang.reflect.Method;

/**
 * The three weapons' innate skills (their cost in data/arcanes_oublies/skill_parameters/, their icons in
 * textures/gui/skills/weapon_innate/):
 * <ul>
 * <li>Murder-Stroke (the Soldier's Longsword): hands on the blade, the hilt swung down as a hammer; knocks down,
 * goes through armour.</li>
 * <li>Desync (the Glitch Blade): three blinks through those ahead, a cut at each.</li>
 * <li>Orbit (the Ring Chakrams): three whirling turns, then two rings of light thrown.</li>
 * </ul>
 * Epic Fight's skill registry is reached by its name, which has not changed; a skill is built with the builder's own
 * {@code build}, whose arguments did (21.12 takes the skill's class too).
 */
public final class EfSkills {
    static final ResourceKey<Registry<Skill>> REGISTRY = ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath("epicfight", "skill"));
    public static final DeferredRegister<Skill> SKILLS = DeferredRegister.create(REGISTRY, ArcanesOublies.MODID);

    public static final DeferredHolder<Skill, Skill> MURDER_STROKE = SKILLS.register("murder_stroke", id -> build(
            SimpleWeaponInnateSkill.createSimpleWeaponInnateBuilder().setAnimations(EfAnimations.LONGSWORD_MURDER_STROKE)
                    .newProperty()
                    .addProperty(AnimationProperty.AttackPhaseProperty.DAMAGE_MODIFIER, ValueModifier.multiplier(2.2F))
                    .addProperty(AnimationProperty.AttackPhaseProperty.ARMOR_NEGATION_MODIFIER, ValueModifier.adder(40.0F))
                    .addProperty(AnimationProperty.AttackPhaseProperty.IMPACT_MODIFIER, ValueModifier.multiplier(2.0F))
                    .addProperty(AnimationProperty.AttackPhaseProperty.STUN_TYPE, StunType.KNOCKDOWN), id));

    public static final DeferredHolder<Skill, Skill> DESYNC = SKILLS.register("desync", id -> build(
            SimpleWeaponInnateSkill.createSimpleWeaponInnateBuilder().setAnimations(EfAnimations.GLITCH_DESYNC)
                    .newProperty()
                    .addProperty(AnimationProperty.AttackPhaseProperty.DAMAGE_MODIFIER, ValueModifier.multiplier(1.3F))
                    .addProperty(AnimationProperty.AttackPhaseProperty.MAX_STRIKES_MODIFIER, ValueModifier.adder(2.0F))
                    .newProperty()
                    .addProperty(AnimationProperty.AttackPhaseProperty.DAMAGE_MODIFIER, ValueModifier.multiplier(1.3F))
                    .addProperty(AnimationProperty.AttackPhaseProperty.MAX_STRIKES_MODIFIER, ValueModifier.adder(2.0F))
                    .newProperty()
                    .addProperty(AnimationProperty.AttackPhaseProperty.DAMAGE_MODIFIER, ValueModifier.multiplier(1.8F))
                    .addProperty(AnimationProperty.AttackPhaseProperty.STUN_TYPE, StunType.LONG), id));

    public static final DeferredHolder<Skill, Skill> ORBIT = SKILLS.register("orbit", id -> build(
            SimpleWeaponInnateSkill.createSimpleWeaponInnateBuilder().setAnimations(EfAnimations.CHAKRAM_ORBIT)
                    .newProperty()
                    .addProperty(AnimationProperty.AttackPhaseProperty.MAX_STRIKES_MODIFIER, ValueModifier.adder(3.0F))
                    .newProperty()
                    .addProperty(AnimationProperty.AttackPhaseProperty.MAX_STRIKES_MODIFIER, ValueModifier.adder(3.0F))
                    .newProperty()
                    .addProperty(AnimationProperty.AttackPhaseProperty.MAX_STRIKES_MODIFIER, ValueModifier.adder(3.0F))
                    .addProperty(AnimationProperty.AttackPhaseProperty.DAMAGE_MODIFIER, ValueModifier.multiplier(1.4F)), id));

    private EfSkills() {}

    /** The builder's own build: {@code build(id)} on 21.17, {@code build(id, class)} on 21.12. */
    static Skill build(SkillBuilder<?> builder, ResourceLocation id) {
        try {
            try {
                Method m = SkillBuilder.class.getMethod("build", ResourceLocation.class);
                return (Skill) m.invoke(builder, id);
            } catch (NoSuchMethodException newer) {
                Method m = SkillBuilder.class.getMethod("build", ResourceLocation.class, Class.class);
                return (Skill) m.invoke(builder, id, SimpleWeaponInnateSkill.class);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not build the skill " + id, e);
        }
    }
}
