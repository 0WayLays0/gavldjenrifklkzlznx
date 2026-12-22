package com.waylays.arcanes.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Distorted: nothing is where it seems to be. Creatures strike and shoot beside (see
 * {@link com.waylays.arcanes.entity.illusion.Deceptions}); a player sees everyone elsewhere than they are, near things far
 * and far things near (see IllusionClient). Only what is seen is changed.
 */
public class DistortedEffect extends MobEffect {
    public DistortedEffect() {
        super(MobEffectCategory.HARMFUL, 0x4FE0A0);
    }
}
