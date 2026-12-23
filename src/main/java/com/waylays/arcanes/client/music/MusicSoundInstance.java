package com.waylays.arcanes.client.music;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.concurrent.CompletableFuture;

/**
 * Music played somewhere: it stays there, and is heard up to {@code range} blocks from there, fading with distance; or
 * music for this player alone, as if in their ears. The sound engine is handed the music's own stream instead of
 * the sound's file. Played in the jukebox (records) volume of the game's sound options.
 */
public final class MusicSoundInstance extends AbstractTickableSoundInstance {
    /** The ranges the music can be heard to, each a sound event of its own (sounds.json), and 0 for "only me". */
    public static final int[] RANGES = {0, 8, 16, 32, 48, 64, 96, 128, 192, 256};

    /** Whose ears it is in, or null if it is played somewhere. */
    @Nullable
    private final Entity listener;
    /** The world it is played in, or null if it is in someone's ears. */
    @Nullable
    private final ResourceKey<Level> world;
    private final MusicStream stream;

    /** In the ears of {@code listener} alone. */
    public MusicSoundInstance(Entity listener, MusicStream stream, float volume) {
        this(listener, null, stream, volume, 0);
        this.relative = true;
        this.attenuation = Attenuation.NONE;
        this.x = this.y = this.z = 0;
    }

    /** At {@code at} in {@code world}, carrying {@code range} blocks. */
    public MusicSoundInstance(ResourceKey<Level> world, Vec3 at, MusicStream stream, float volume, int range) {
        this(null, world, stream, volume, range);
        this.relative = false;
        this.attenuation = Attenuation.LINEAR;
        moveTo(at);
    }

    private MusicSoundInstance(@Nullable Entity listener, @Nullable ResourceKey<Level> world, MusicStream stream, float volume, int range) {
        super(SoundEvent.createVariableRangeEvent(location(range)), SoundSource.RECORDS, SoundInstance.createUnseededRandom());
        this.listener = listener;
        this.world = world;
        this.stream = stream;
        this.volume = volume;
        this.pitch = 1;
        this.looping = false;
        this.delay = 0;
    }

    /** The nearest range there is a sound event for. */
    public static int snap(int range) {
        int best = RANGES[0];
        for (int r : RANGES) {
            if (Math.abs(r - range) < Math.abs(best - range)) {
                best = r;
            }
        }
        return best;
    }

    /** The sound event music carrying {@code range} blocks is played as (declared in sounds.json). */
    public static net.minecraft.resources.ResourceLocation location(int range) {
        int r = snap(range);
        return ArcanesOublies.id(r <= 0 ? "music_player.self" : "music_player.r" + r);
    }

    /** Plays from elsewhere, without starting again. */
    public void moveTo(Vec3 at) {
        this.x = at.x;
        this.y = at.y;
        this.z = at.z;
    }

    public void setVolume(float volume) {
        this.volume = volume;
    }

    public MusicStream stream() {
        return stream;
    }

    @Override
    public void tick() {
        Level here = Minecraft.getInstance().level;
        if (listener != null ? listener.isRemoved() : here == null || !here.dimension().equals(world)) {
            stop();
        }
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public CompletableFuture<AudioStream> getStream(SoundBufferLibrary soundBuffers, Sound sound, boolean looping) {
        return CompletableFuture.completedFuture(stream);
    }
}
