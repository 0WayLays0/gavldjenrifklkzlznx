package com.waylays.arcanes.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Bleeding: kept registered only so worlds that knew it still load; it does nothing. */
public class BleedingEffect extends MobEffect {
    public BleedingEffect() {
        super(MobEffectCategory.HARMFUL, 0x8A0E12);
    }

    /** Bleeding was taken out of the addon: nothing gives it any more, and one still on a creature (an old world, a command) does nothing. */
    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return false;
    }
}
