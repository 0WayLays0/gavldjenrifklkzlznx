package com.waylays.arcanes.effect;

import com.waylays.arcanes.ArcanesOublies;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** What Titan's Judgment leaves its caster with: hardly any mana comes back, spells are weaker, steps and blows slower. */
public class TelluricFatigueEffect extends MobEffect {
    public TelluricFatigueEffect() {
        super(MobEffectCategory.HARMFUL, 0x6E5A44);
        addAttributeModifier(AttributeRegistry.MANA_REGEN, ArcanesOublies.id("effect.telluric_fatigue.mana_regen"), -.8, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(AttributeRegistry.SPELL_POWER, ArcanesOublies.id("effect.telluric_fatigue.spell_power"), -.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, ArcanesOublies.id("effect.telluric_fatigue.speed"), -.15, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.ATTACK_SPEED, ArcanesOublies.id("effect.telluric_fatigue.attack_speed"), -.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
