package com.waylays.arcanes.effect;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * The strength of a colossus (Colossus Stride): heavier blows, which throw back; stone on the limbs; a stride that takes a
 * whole block in its way; falls that hardly hurt (they hurt those below: see the spell's scene). Only the blows grow with
 * its level: all the rest is the same at every one.
 */
public class ColossusEffect extends MobEffect {
    private static final ResourceLocation DAMAGE = ArcanesOublies.id("effect.colossus.damage");

    public ColossusEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xC8963C);
        addAttributeModifier(Attributes.ATTACK_KNOCKBACK, ArcanesOublies.id("effect.colossus.push"), 1, AttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(Attributes.ARMOR, ArcanesOublies.id("effect.colossus.armor"), 4, AttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(Attributes.STEP_HEIGHT, ArcanesOublies.id("effect.colossus.step"), .5, AttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(Attributes.SAFE_FALL_DISTANCE, ArcanesOublies.id("effect.colossus.safe_fall"), 5, AttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(Attributes.FALL_DAMAGE_MULTIPLIER, ArcanesOublies.id("effect.colossus.fall_damage"), -.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, ArcanesOublies.id("effect.colossus.knockback"), .1, AttributeModifier.Operation.ADD_VALUE);
    }

    /** What its bearer's blows gain. */
    public static int damage(int amplifier) {
        return 3 + Math.min(5, amplifier);
    }

    @Override
    public void addAttributeModifiers(AttributeMap attributes, int amplifier) {
        super.addAttributeModifiers(attributes, 0);
        AttributeInstance blows = attributes.getInstance(Attributes.ATTACK_DAMAGE);
        if (blows != null) {
            blows.removeModifier(DAMAGE);
            blows.addPermanentModifier(new AttributeModifier(DAMAGE, damage(amplifier), AttributeModifier.Operation.ADD_VALUE));
        }
    }

    @Override
    public void removeAttributeModifiers(AttributeMap attributes) {
        super.removeAttributeModifiers(attributes);
        AttributeInstance blows = attributes.getInstance(Attributes.ATTACK_DAMAGE);
        if (blows != null) {
            blows.removeModifier(DAMAGE);
        }
    }
}
