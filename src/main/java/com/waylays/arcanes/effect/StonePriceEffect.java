package com.waylays.arcanes.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/**
 * The Philosopher's Stone's price, on its caster for three minutes: now and then, at random, their sight goes for ten
 * seconds.
 */
public class StonePriceEffect extends MobEffect {
    /** How long the sight goes each time, and the odds a second that it does. */
    public static final int BLIND = 200, ODDS = 12;

    public StonePriceEffect() {
        super(MobEffectCategory.HARMFUL, 0x5A1030);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 20 == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (!entity.level().isClientSide && !entity.hasEffect(MobEffects.BLINDNESS) && entity.getRandom().nextInt(ODDS) == 0) {
            entity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLIND, 0, false, true, true));
        }
        return true;
    }
}
