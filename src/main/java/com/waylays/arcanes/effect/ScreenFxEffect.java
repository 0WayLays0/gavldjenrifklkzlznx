package com.waylays.arcanes.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * An effect seen on the screen of the player who has it, and nothing more (drawn by rp/screen/client/ScreenFxClient):
 * spotted sight, veins creeping in from the edges (violet, red or green), blurred sight, crystals growing from the edges,
 * sweat, stains. Stronger at each level. Given like any effect (/effect, or a consequence's effects, /arcanes seteffetconséquence).
 */
public class ScreenFxEffect extends MobEffect {
    public ScreenFxEffect(int color) {
        super(MobEffectCategory.HARMFUL, color);
    }
}
