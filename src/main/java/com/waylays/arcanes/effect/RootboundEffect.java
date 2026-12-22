package com.waylays.arcanes.effect;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Rootbound (the Rootbound Flask): roots take hold in whoever drank it. Their wounds close quickly (one health every 15
 * ticks), blows bite less (+8 armour, +4 toughness) and nothing pushes them, but they walk a third slower and hardly jump.
 */
public class RootboundEffect extends MobEffect {
    public static final int HEAL_EVERY = 15;

    public RootboundEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x6FB23C);
        addAttributeModifier(Attributes.ARMOR, ArcanesOublies.id("effect.rootbound.armor"), 8, AttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(Attributes.ARMOR_TOUGHNESS, ArcanesOublies.id("effect.rootbound.toughness"), 4, AttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, ArcanesOublies.id("effect.rootbound.knockback"), 1, AttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, ArcanesOublies.id("effect.rootbound.speed"), -.33, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.JUMP_STRENGTH, ArcanesOublies.id("effect.rootbound.jump"), -.3, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % HEAL_EVERY == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.getHealth() < entity.getMaxHealth()) {
            entity.heal(1);
        }
        return true;
    }
}
