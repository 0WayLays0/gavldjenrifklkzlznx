package com.waylays.arcanes.spells.boss;

import com.waylays.arcanes.spells.SpellUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Shared effects of Boss Magic. Everything it shows is built of blocks on the client (its warning zones and its scenes),
 * with no particles: what the server adds is sound and the screen shaking.
 */
public final class BossFx {
    private BossFx() {}

    /** A heavy blow on the ground: a deep boom and the screen shaking. */
    public static void impact(ServerLevel level, Vec3 at, float radius, SoundEvent sound) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, 3f, .6f + level.random.nextFloat() * .15f);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2.5f, .5f);
        SpellUtil.cameraShake(level, at, 20, radius * 3);
    }
}
