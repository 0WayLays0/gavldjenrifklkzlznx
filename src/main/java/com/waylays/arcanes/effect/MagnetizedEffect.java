package com.waylays.arcanes.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Struck by magnetised iron: a magnet draws and throws them as if they wore metal (see entity/magnet/Metallic). */
public class MagnetizedEffect extends MobEffect {
    public MagnetizedEffect() {
        super(MobEffectCategory.HARMFUL, 0xC8324E);
    }
}
