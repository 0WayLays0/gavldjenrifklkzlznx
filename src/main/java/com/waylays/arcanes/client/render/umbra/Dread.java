package com.waylays.arcanes.client.render.umbra;

import com.waylays.arcanes.registry.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Being afraid of the void, as whoever is near one who calls on it is (never the one who does): there is less light, their
 * heart is heard, quicker the nearer it is, and now and then someone goes by at the edge of their sight, who is not there.
 * {@link VoidSight} draws it. As weak as the "distortion effects" of the game's options are set to be.
 */
final class Dread {
    private static final RandomSource RANDOM = RandomSource.create();
    /** How afraid (0 to 1); when their heart last beat, and is to again; when someone last came by, for how long, from which side, how far in. */
    static float fear, beatAt = -100, nextBeat;
    private static float shadeAt = -1000, shadeFor = 1, nextShade, side = 1, in;

    private Dread() {}

    /** Brought up to {@code now} (ticks): there is {@code want} (0 to 1) to be afraid of; {@code step}: how quickly it comes. */
    static void tick(Minecraft mc, float want, float now, float step) {
        LocalPlayer p = mc.player;
        if (p == null || p.isSpectator() || !p.isAlive()) {
            want = 0;
        } else if (p.hasEffect(ModEffects.DREAD)) {
            want = 1;
        }
        fear += (want - fear) * Math.min(1, step * (want > fear ? .6f : .25f));
        if (fear < .01f) {
            fear = 0;
            return;
        }
        // The clock of the world may have been set back
        if (nextBeat > now + 200 || nextShade > now + 600) {
            nextBeat = nextShade = now;
        }
        if (now >= nextBeat && fear > .12f) {
            beatAt = now;
            nextBeat = now + Mth.lerp(fear, 34, 15);
            mc.getSoundManager().play(new SimpleSoundInstance(SoundEvents.WARDEN_HEARTBEAT.getLocation(), SoundSource.AMBIENT, .25f + .75f * fear, .85f + .2f * fear, RANDOM, false, 0,
                    SoundInstance.Attenuation.NONE, 0, 0, 0, true));
        }
        if (now >= nextShade && fear > .35f) {
            shadeAt = now;
            shadeFor = 13 + 20 * RANDOM.nextFloat();
            side = RANDOM.nextBoolean() ? 1 : -1;
            in = .28f + .32f * RANDOM.nextFloat();
            nextShade = now + shadeFor + (40 + 110 * RANDOM.nextFloat()) / fear;
        }
    }

    private static float scale() {
        return Minecraft.getInstance().options.screenEffectScale().get().floatValue();
    }

    /** How much light there is less. */
    static float dark() {
        return fear * (.35f + .65f * scale());
    }

    /** How hard their heart beats right now: twice, close together, and dying away. */
    static float beat(float now) {
        float t = now - beatAt;
        return t < 0 || t > 14 ? 0 : (Mth.clamp(t, 0, 1) * (float) Math.exp(-t / 2.4f) + (t > 5 ? .65f * (float) Math.exp(-(t - 5) / 2.6f) : 0)) * scale();
    }

    /** How much of the one who goes by there is to be seen, and where across the picture (-1 to 1). */
    static float[] shade(float now) {
        float t = (now - shadeAt) / shadeFor;
        if (t <= 0 || t >= 1) {
            return new float[]{0, 0};
        }
        float s = Mth.sin(t * Mth.PI);
        // In from the edge, and on past it: it does not come back the way it came
        return new float[]{Math.min(1, s * 1.5f) * Math.min(1, fear * 1.2f) * scale(), side * (1.16f - in * s - .22f * (t - .5f))};
    }

    /** For the smoke test: as afraid as can be, and someone just there. */
    static void now(float now) {
        fear = 1;
        beatAt = now - 1;
        nextBeat = nextShade = now + 100;
        shadeFor = 20;
        shadeAt = now - 9;
        side = 1;
        in = .5f;
    }

    static void forget() {
        fear = 0;
        beatAt = shadeAt = -1000;
        nextBeat = nextShade = 0;
    }
}
