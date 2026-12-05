package com.waylays.arcanes.client;

import com.mojang.logging.LogUtils;
import com.waylays.arcanes.network.SpellParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.RandomSource;
import org.slf4j.Logger;

/**
 * Client: spawns a tick's worth of spell particles, burst by burst, as vanilla does with its particle packet: as far
 * as the server sent them (further than vanilla's own), and as many as the player's Particles setting lets through
 * (before, they all came whatever it said, and turning it down did nothing for the spells).
 */
public final class SpellParticlesClient {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final RandomSource RANDOM = RandomSource.create();

    private SpellParticlesClient() {}

    public static void spawn(SpellParticles.Batch batch) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        ParticleStatus setting = Minecraft.getInstance().options.particles().get();
        for (SpellParticles.Burst b : batch.bursts()) {
            try {
                if (b.count() == 0) {
                    // A single particle that flies along (dx, dy, dz) scaled by the speed
                    if (shown(b.particle(), setting)) {
                        level.addParticle(b.particle(), true, b.x(), b.y(), b.z(), b.speed() * b.dx(), b.speed() * b.dy(), b.speed() * b.dz());
                    }
                    continue;
                }
                for (int i = 0; i < b.count(); i++) {
                    if (!shown(b.particle(), setting)) {
                        continue;
                    }
                    double ox = RANDOM.nextGaussian() * b.dx();
                    double oy = RANDOM.nextGaussian() * b.dy();
                    double oz = RANDOM.nextGaussian() * b.dz();
                    double vx = RANDOM.nextGaussian() * b.speed();
                    double vy = RANDOM.nextGaussian() * b.speed();
                    double vz = RANDOM.nextGaussian() * b.speed();
                    level.addParticle(b.particle(), true, b.x() + ox, b.y() + oy, b.z() + oz, vx, vy, vz);
                }
            } catch (Throwable t) {
                LOGGER.warn("Could not spawn spell particle {}", b.particle(), t);
            }
        }
    }

    /** Whether a particle is shown at this Particles setting: as the game decides for those it is sent (decreased: two in three; minimal: none). */
    private static boolean shown(ParticleOptions particle, ParticleStatus setting) {
        if (setting == ParticleStatus.ALL || particle.getType().getOverrideLimiter()) {
            return true;
        }
        return setting == ParticleStatus.DECREASED && RANDOM.nextInt(3) != 0;
    }
}
