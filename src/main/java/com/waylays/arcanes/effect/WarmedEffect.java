package com.waylays.arcanes.effect;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Warmed (Heat Debt): the warmth of another in one's veins, 15% quicker to strike. */
public class WarmedEffect extends MobEffect {
    public WarmedEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFF8A5C);
        addAttributeModifier(Attributes.ATTACK_SPEED, ArcanesOublies.id("effect.warmed.attack_speed"), .15, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
