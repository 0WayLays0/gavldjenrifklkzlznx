package com.waylays.arcanes.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Swallowed by the void (the Portal of Judgement): only a sign, on the one held and on their screen. The holding itself
 * is done by {@link com.waylays.arcanes.spells.rune.AlchemyPrices}.
 */
public class VoidBoundEffect extends MobEffect {
    public VoidBoundEffect() {
        super(MobEffectCategory.HARMFUL, 0x1A0828);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return false;
    }
}
