package com.waylays.arcanes.entity.illusion;

import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.spells.SpellUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.Vec3;

/** What a Phantom Sound sounds like, where there is no one and nothing. */
public enum PhantomCry {
    STEPS("steps", 100),
    VOICES("voices", 110),
    GROWL("growl", 70),
    BLAST("blast", 24),
    DOOR("door", 60),
    SCREAM("scream", 40);

    private final String id;
    private final int life;

    PhantomCry(String id, int life) {
        this.id = id;
        this.life = life;
    }

    public String id() {
        return id;
    }

    /** How long it goes on, in ticks. */
    public int life() {
        return life;
    }

    public static PhantomCry of(int i) {
        PhantomCry[] all = values();
        return all[Mth.clamp(i, 0, all.length - 1)];
    }

    /** Plays what is to be heard at tick {@code t} of it, at {@code at} (whoever walks there walks {@code way}). Returns whether anything was. */
    boolean play(Level level, Vec3 at, Vec3 way, int t) {
        switch (this) {
            case STEPS -> {
                // Someone walks past, then runs
                int every = t < 50 ? 8 : 5;
                if (t % every != 0) {
                    return false;
                }
                Vec3 foot = SpellUtil.groundAt(level, at.add(way.scale(t < 50 ? (t - 25) * .11 : 2.75 + (t - 50) * .2)), 3, 1);
                SoundType ground = level.getBlockState(BlockPos.containing(foot.x, foot.y - .2, foot.z)).getSoundType();
                hear(level, foot, ground.getStepSound(), .75f, ground.getPitch() * (.94f + level.random.nextFloat() * .12f));
                return true;
            }
            case VOICES -> {
                if (t % 26 != 2) {
                    return false;
                }
                hear(level, at.add(way.scale(t % 52 < 26 ? .8 : -.8)).add(0, 1.5, 0), ModSounds.ILLUSION_VOICE.get(), 1.3f, t % 52 < 26 ? .82f : 1.12f);
                return true;
            }
            case GROWL -> {
                if (t == 2) {
                    hear(level, at.add(0, 1, 0), SoundEvents.RAVAGER_ROAR, 1.6f, .7f);
                } else if (t == 36) {
                    hear(level, at.add(0, 1, 0), SoundEvents.WARDEN_ANGRY, 1.8f, .8f);
                } else if (t % 12 == 0) {
                    hear(level, at.add(way.scale(t * .04)), SoundEvents.RAVAGER_STEP, .9f, .8f);
                }
                return t % 12 == 0 || t == 2 || t == 36;
            }
            case BLAST -> {
                if (t != 2) {
                    return false;
                }
                hear(level, at, SoundEvents.GENERIC_EXPLODE.value(), 4, .85f);
                return true;
            }
            case DOOR -> {
                switch (t) {
                    case 2 -> hear(level, at.add(0, 1, 0), SoundEvents.WOODEN_DOOR_OPEN, 1.1f, .9f);
                    case 14, 22 -> hear(level, at.add(way.scale((t - 10) * .1)), SoundEvents.WOOD_STEP, .8f, 1);
                    case 32 -> hear(level, at, SoundEvents.CHEST_OPEN, 1, .95f);
                    case 50 -> hear(level, at.add(0, 1, 0), SoundEvents.WOODEN_DOOR_CLOSE, 1.2f, .85f);
                    default -> {
                        return false;
                    }
                }
                return true;
            }
            default -> {
                if (t != 2) {
                    return false;
                }
                hear(level, at.add(0, 1.6, 0), ModSounds.ILLUSION_SCREAM.get(), 2.6f, .95f + level.random.nextFloat() * .15f);
                return true;
            }
        }
    }

    private static void hear(Level level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }
}
