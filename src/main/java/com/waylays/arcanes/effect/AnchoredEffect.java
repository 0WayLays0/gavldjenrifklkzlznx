package com.waylays.arcanes.effect;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Rooted in the ground (Colossus Stride, standing still): each degree is a third of not being moved at all, and more stone. */
public class AnchoredEffect extends MobEffect {
    public AnchoredEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xA87A34);
        addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, ArcanesOublies.id("effect.anchored.knockback"), .3, AttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(Attributes.ARMOR, ArcanesOublies.id("effect.anchored.armor"), 2, AttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(Attributes.ARMOR_TOUGHNESS, ArcanesOublies.id("effect.anchored.toughness"), 1.5, AttributeModifier.Operation.ADD_VALUE);
    }
}
