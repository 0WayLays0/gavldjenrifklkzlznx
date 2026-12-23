package com.waylays.arcanes.client.music;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.network.MusicPackets;
import com.waylays.arcanes.rp.RpConfig;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;

/**
 * The player's own music: the track playing (from where the player set it off, wherever they go then, heard as far as its
 * range; or in their ears only), the queue it came from, where it is in it, paused or not; next, previous, repeat and
 * shuffle. The server is told what plays and where, so that the players near there hear it too.
 */
public final class MusicPlayer {
    private static final Random RANDOM = new Random();

    @Nullable
    private static MusicLibrary.Track current;
    private static List<MusicLibrary.Track> queue = new ArrayList<>();
    private static final List<Integer> order = new ArrayList<>();
    private static int index;
    @Nullable
    private static byte[] bytes;
    @Nullable
    private static String hash;
    private static int lengthMs;
    private static boolean paused;
    private static boolean loading;
    /** Where the music is played: where the player was when they set it off (or had it brought to them). */
    @Nullable
    private static ResourceKey<Level> world;
    @Nullable
    private static Vec3 place;
    /** Where it is in the track, ms, and the moment that was last brought up to date. */
    private static double positionMs;
    private static long lastNanos;
    @Nullable
    private static MusicSoundInstance instance;
    @Nullable
    private static MusicStream.Levels levels;
    /** Restarts of a stream that stopped by itself (the player died, changed worlds) without getting anywhere. */
    private static int stalls;
    private static double stallFrom;
    /**
     * Whether the sound engine has played the current sound at all, and ticks since it was last tried: with no sound
     * device (or the engine off) the music goes on silently, its clock running, and is tried again now and then.
     */
    private static boolean heardOnce;
    private static int silentTicks;
    /** The next piece of the file to send up to the server (-1: none), and those sent the server has not yet answered. */
    private static int uploadNext = -1;
    private static int uploadUnanswered;
    /** How much may still go up (bytes): the server's rate's share of each tick, saved up for a few ticks at most. */
    private static long uploadAllowance;
    private static int sentRange = -1;
    /** When the playing track last changed (for the note shown on the screen's corner). */
    private static long changedAt;
    private static int generation;

    private MusicPlayer() {}

    @Nullable
    public static MusicLibrary.Track current() {
        return current;
    }

    public static boolean playing() {
        return current != null && !paused;
    }

    public static boolean paused() {
        return paused;
    }

    public static boolean loading() {
        return loading;
    }

    public static long positionMs() {
        return (long) positionMs;
    }

    public static int lengthMs() {
        return lengthMs > 0 ? lengthMs : current != null ? current.lengthMs : 0;
    }

    public static long changedAt() {
        return changedAt;
    }

    @Nullable
    public static String hash() {
        return hash;
    }

    @Nullable
    public static byte[] bytes() {
        return bytes;
    }

    /** How loud the music is now, 0 to 1 (for the dancing bars), {@code aheadMs} later. */
    public static float level(long aheadMs) {
        MusicStream.Levels l = levels;
        return l == null || !playing() ? 0 : l.at((long) positionMs + aheadMs);
    }

    /** Whether the sound engine is playing it now. */
    public static boolean soundActive() {
        return instance != null && Minecraft.getInstance().getSoundManager().isActive(instance);
    }

    public static List<MusicLibrary.Track> queue() {
        return queue;
    }

    // ---------------------------------------------------------------- control

    /** Plays {@code track}, the queue then being {@code from} (the list it was chosen in). */
    public static void play(MusicLibrary.Track track, List<MusicLibrary.Track> from) {
        queue = new ArrayList<>(from);
        if (!queue.contains(track)) {
            queue.add(0, track);
        }
        reorder(queue.indexOf(track));
        settleHere();
        load(track);
    }

    /** The music is played from where the player is now. */
    private static void settleHere() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            world = mc.player.level().dimension();
            place = mc.player.position().add(0, mc.player.getBbHeight() * .6, 0);
        }
    }

    /** Whether the music is played somewhere, not in the player's ears only. */
    public static boolean placed() {
        return current != null && place != null && MusicLibrary.get().range > 0;
    }

    /** How far from the player the music is played, blocks; -1 if in another world. */
    public static double distance() {
        Minecraft mc = Minecraft.getInstance();
        return place == null || mc.player == null || !mc.player.level().dimension().equals(world) ? -1 : Math.sqrt(mc.player.position().distanceToSqr(place));
    }

    /** Brings the music to where the player is, as it plays. */
    public static void bringHere() {
        if (!placed()) {
            return;
        }
        boolean far = away();
        settleHere();
        if (paused || loading) {
            return;
        }
        if (far || instance == null) {
            startAt(positionMs);
        } else {
            instance.moveTo(place);
            tellServer();
        }
    }

    /** Whether the player is in another world than their music: they do not hear it, but it goes on for those there. */
    private static boolean away() {
        Minecraft mc = Minecraft.getInstance();
        return placed() && mc.level != null && !mc.level.dimension().equals(world);
    }

    /** The order the queue plays in: in order, or shuffled with {@code first} first. */
    private static void reorder(int first) {
        order.clear();
        for (int i = 0; i < queue.size(); i++) {
            order.add(i);
        }
        if (MusicLibrary.get().shuffle) {
            java.util.Collections.shuffle(order, RANDOM);
            order.remove(Integer.valueOf(first));
            order.add(0, first);
            index = 0;
        } else {
            index = Math.max(0, first);
        }
    }

    public static void setShuffle(boolean shuffle) {
        MusicLibrary lib = MusicLibrary.get();
        lib.shuffle = shuffle;
        lib.save();
        if (current != null && queue.contains(current)) {
            reorder(queue.indexOf(current));
        }
    }

    public static void setRepeat(MusicLibrary.Repeat repeat) {
        MusicLibrary lib = MusicLibrary.get();
        lib.repeat = repeat;
        lib.save();
        if (instance != null) {
            instance.stream().setLoop(repeat == MusicLibrary.Repeat.ONE);
        }
        tellServer();
    }

    public static void setVolume(float volume) {
        MusicLibrary lib = MusicLibrary.get();
        lib.volume = Math.max(0, Math.min(1, volume));
        if (instance != null) {
            instance.setVolume(lib.volume);
        }
    }

    /** Saves the volume once the slider is let go, and tells those who hear it. */
    public static void volumeSettled() {
        MusicLibrary.get().save();
        tellServer();
    }

    public static void setRange(int range) {
        MusicLibrary lib = MusicLibrary.get();
        int r = MusicSoundInstance.snap(range);
        if (r == lib.range) {
            return;
        }
        if (lib.range <= 0) {
            // Out of the player's ears: it is played from here
            settleHere();
        }
        lib.range = r;
        lib.save();
        // How far it carries is part of how the sound is made: it starts again from where it is
        if (playing()) {
            startAt(positionMs);
        }
    }

    private static void load(MusicLibrary.Track track) {
        stopSound();
        current = track;
        paused = false;
        loading = true;
        positionMs = 0;
        lengthMs = track.lengthMs;
        bytes = null;
        hash = null;
        uploadNext = -1;
        changedAt = System.currentTimeMillis();
        int gen = ++generation;
        CompletableFuture.supplyAsync(() -> {
            try {
                byte[] data = track.read();
                String h = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(data));
                int len = MusicDecoders.lengthMs(data, track.ext);
                return new Object[] {data, h, len};
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }, Util.backgroundExecutor()).whenComplete((r, err) -> Minecraft.getInstance().execute(() -> {
            if (gen != generation) {
                return;
            }
            loading = false;
            if (err != null || r == null) {
                ArcanesOublies.LOGGER.warn("Could not read the music file {}", track.id, err);
                current = null;
                return;
            }
            bytes = (byte[]) r[0];
            hash = (String) r[1];
            int len = (Integer) r[2];
            if (len > 0) {
                lengthMs = len;
                track.lengthMs = len;
            }
            levels = new MusicStream.Levels();
            startAt(0);
        }));
    }

    /** Starts the sound again {@code ms} into the track (to seek, to resume, after a change of range). */
    private static void startAt(double ms) {
        Minecraft mc = Minecraft.getInstance();
        stopSound();
        if (current == null || bytes == null || mc.player == null) {
            return;
        }
        MusicLibrary lib = MusicLibrary.get();
        if (place == null) {
            settleHere();
        }
        try {
            if (!away()) {
                MusicStream stream = new MusicStream(bytes, current.ext, (long) ms, lib.repeat == MusicLibrary.Repeat.ONE, levels);
                instance = lib.range <= 0 ? new MusicSoundInstance(mc.player, stream, lib.volume) : new MusicSoundInstance(world, place, stream, lib.volume, lib.range);
                mc.getSoundManager().play(instance);
                mc.getMusicManager().stopPlaying();
            }
            heardOnce = false;
            silentTicks = 0;
        } catch (Exception | LinkageError e) {
            ArcanesOublies.LOGGER.warn("Could not play the music file {}", current.id, e);
            instance = null;
            return;
        }
        positionMs = ms;
        lastNanos = System.nanoTime();
        paused = false;
        tellServer();
    }

    private static void stopSound() {
        if (instance != null) {
            Minecraft.getInstance().getSoundManager().stop(instance);
            instance = null;
        }
    }

    public static void togglePause() {
        if (current == null) {
            return;
        }
        if (paused) {
            paused = false;
            startAt(positionMs);
        } else {
            paused = true;
            stopSound();
            PacketDistributor.sendToServer(new MusicPackets.Stop());
            sentRange = -1;
        }
    }

    public static void seek(double ms) {
        if (current == null || bytes == null) {
            return;
        }
        double to = Math.max(0, Math.min(ms, Math.max(0, lengthMs() - 500)));
        if (paused) {
            positionMs = to;
        } else {
            startAt(to);
        }
    }

    public static void stop() {
        generation++;
        stopSound();
        if (current != null && Minecraft.getInstance().getConnection() != null) {
            PacketDistributor.sendToServer(new MusicPackets.Stop());
        }
        current = null;
        bytes = null;
        hash = null;
        paused = false;
        loading = false;
        positionMs = 0;
        place = null;
        world = null;
        sentRange = -1;
        uploadNext = -1;
    }

    public static void next() {
        step(1, true);
    }

    /** Back to the start of the track, or (within its first seconds) to the one before. */
    public static void previous() {
        if (positionMs > 3000) {
            seek(0);
        } else {
            step(-1, true);
        }
    }

    /** Moves {@code by} places in the queue; at its ends, around if {@code wrap} or repeating it all, else stops. */
    private static void step(int by, boolean wrap) {
        if (queue.isEmpty() || order.isEmpty()) {
            stop();
            return;
        }
        int next = index + by;
        if (next < 0 || next >= order.size()) {
            if (!wrap && MusicLibrary.get().repeat != MusicLibrary.Repeat.ALL) {
                stop();
                return;
            }
            next = Math.floorMod(next, order.size());
        }
        index = next;
        int at = order.get(index);
        if (at >= 0 && at < queue.size()) {
            load(queue.get(at));
        }
    }

    /** Tells the server what plays (or that nothing does, for the player's ears only). */
    private static void tellServer() {
        if (Minecraft.getInstance().getConnection() == null || current == null || hash == null || paused) {
            return;
        }
        MusicLibrary lib = MusicLibrary.get();
        if (lib.range <= 0) {
            if (sentRange != 0) {
                PacketDistributor.sendToServer(new MusicPackets.Stop());
                sentRange = 0;
            }
            return;
        }
        int size = bytes == null ? 0 : bytes.length;
        PacketDistributor.sendToServer(new MusicPackets.Start(hash, current.artist != null ? current.artist + " - " + current.title : current.title,
                lib.volume, lib.range, lib.repeat == MusicLibrary.Repeat.ONE, (int) positionMs, lengthMs(), size, world, place));
        sentRange = lib.range;
    }

    /** The server wants the file: someone near hears it and has not got it (once on its way, it goes on). */
    static void sendUp(String wanted) {
        if (wanted.equals(hash) && bytes != null && bytes.length <= MusicPackets.MAX_FILE && uploadNext < 0) {
            uploadNext = 0;
            uploadUnanswered = 0;
        }
    }

    /** The server got a piece sent up: another may go; or it wants no more of it now. */
    static void upGot(String of, boolean more) {
        if (!of.equals(hash)) {
            return;
        }
        if (uploadUnanswered > 0) {
            uploadUnanswered--;
        }
        if (!more) {
            uploadNext = -1;
        }
    }

    // ---------------------------------------------------------------- each tick

    public static void tick(Minecraft mc) {
        long now = System.nanoTime();
        if (current != null && !paused && !loading && !mc.isPaused()) {
            positionMs += (now - lastNanos) / 1e6;
        }
        lastNanos = now;
        // Sending a file up: a few pieces on their way at once, the next once the server has got them, no faster than
        // the server's rate (the game's own packets, moves and commands, never wait long behind the music)
        long perTick = Math.max(64, RpConfig.get(RpConfig.MUSIC_RATE, 2048)) * 1024L / 20;
        uploadAllowance = Math.min(uploadAllowance + perTick, perTick * 4 + MusicPackets.UP_CHUNK);
        if (uploadNext >= 0 && bytes != null && hash != null && mc.getConnection() != null) {
            int total = Math.max(1, (bytes.length + MusicPackets.UP_CHUNK - 1) / MusicPackets.UP_CHUNK);
            while (uploadNext < total && uploadUnanswered < MusicPackets.UP_WINDOW && uploadAllowance > 0) {
                int from = uploadNext * MusicPackets.UP_CHUNK;
                int len = Math.min(MusicPackets.UP_CHUNK, bytes.length - from);
                byte[] piece = new byte[len];
                System.arraycopy(bytes, from, piece, 0, len);
                PacketDistributor.sendToServer(new MusicPackets.Upload(hash, uploadNext, total, piece));
                uploadNext++;
                uploadUnanswered++;
                uploadAllowance -= Math.max(1, len);
            }
            if (uploadNext >= total) {
                uploadNext = -1;
            }
        }
        if (current == null || paused || loading) {
            return;
        }
        if (mc.player == null) {
            return;
        }
        if (away()) {
            // In another world than the music: it goes on there without them, one track after the other
            stopSound();
            if (lengthMs() > 0 && positionMs >= lengthMs() - 250) {
                if (MusicLibrary.get().repeat == MusicLibrary.Repeat.ONE) {
                    startAt(0);
                } else {
                    step(1, false);
                }
            }
            return;
        }
        SoundManager sounds = mc.getSoundManager();
        boolean active = instance != null && sounds.isActive(instance);
        if (active) {
            heardOnce = true;
        }
        if (!active) {
            boolean ended = instance != null && instance.stream().ended();
            int len = lengthMs();
            if (ended || len > 0 && positionMs >= len - 250) {
                stalls = 0;
                if (MusicLibrary.get().repeat == MusicLibrary.Repeat.ONE) {
                    startAt(0);
                } else {
                    step(1, false);
                }
            } else if (instance != null && !heardOnce) {
                // It never started: no sound device, or the sound engine is off. The music goes on silently (its clock,
                // the bars, the other players' music all go on), and is tried again every five seconds
                if (++silentTicks >= 100) {
                    startAt(positionMs);
                }
            } else {
                // Stopped by itself (the player died, changed worlds, the sounds were reloaded): on again from where it was
                if (Math.abs(positionMs - stallFrom) < 500) {
                    stalls++;
                } else {
                    stalls = 0;
                }
                stallFrom = positionMs;
                if (stalls < 5) {
                    startAt(positionMs);
                } else {
                    ArcanesOublies.LOGGER.warn("The music keeps stopping: {}", current.id);
                    stop();
                }
            }
        } else if (mc.level != null && mc.level.getGameTime() % 100 == 0 && (!placed() || distance() < MusicLibrary.get().range)) {
            // The game's own music would play over it (out of its range, it may)
            mc.getMusicManager().stopPlaying();
        }
    }

    /** Leaving the world: the music stops (the queue is kept). */
    public static void onLeave() {
        stopSound();
        current = null;
        bytes = null;
        hash = null;
        paused = false;
        loading = false;
        place = null;
        world = null;
        sentRange = -1;
        uploadNext = -1;
        generation++;
    }
}
