package com.waylays.arcanes.client;

import com.mojang.logging.LogUtils;
import com.waylays.arcanes.network.SpellParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import org.slf4j.Logger;

/** Client: spawns a tick's worth of spell particles, burst by burst, as vanilla does with its particle packet. */
public final class SpellParticlesClient {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final RandomSource RANDOM = RandomSource.create();

    private SpellParticlesClient() {}

    public static void spawn(SpellParticles.Batch batch) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        for (SpellParticles.Burst b : batch.bursts()) {
            try {
                if (b.count() == 0) {
                    // A single particle that flies along (dx, dy, dz) scaled by the speed
                    level.addParticle(b.particle(), true, b.x(), b.y(), b.z(), b.speed() * b.dx(), b.speed() * b.dy(), b.speed() * b.dz());
                    continue;
                }
                for (int i = 0; i < b.count(); i++) {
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
}
