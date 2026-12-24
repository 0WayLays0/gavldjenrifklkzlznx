package com.waylays.arcanes.effect;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Bone Fracture: what a broken bone costs when no other mod brings an effect of that name (see
 * {@code rp/medical/ConsequenceEffects#BONE_FRACTURE}): 10% less speed, strength and quickness in striking per level.
 */
public class BoneFractureEffect extends MobEffect {
    public BoneFractureEffect() {
        super(MobEffectCategory.HARMFUL, 0xE8DCC0);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, ArcanesOublies.id("effect.bone_fracture.speed"), -.10, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.ATTACK_DAMAGE, ArcanesOublies.id("effect.bone_fracture.damage"), -.10, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.ATTACK_SPEED, ArcanesOublies.id("effect.bone_fracture.attack_speed"), -.10, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
