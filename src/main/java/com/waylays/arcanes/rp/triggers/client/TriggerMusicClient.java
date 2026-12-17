package com.waylays.arcanes.rp.triggers.client;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.music.MusicLibrary;
import com.waylays.arcanes.client.music.MusicSoundInstance;
import com.waylays.arcanes.client.music.MusicStream;
import com.waylays.arcanes.client.music.RemoteMusic;
import com.waylays.arcanes.network.MusicPackets;
import com.waylays.arcanes.rp.triggers.TriggerNet;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The zone triggers' music on this player's side. Sending: a file of the game master's music folder goes up to the
 * server a piece at a time (a few on their way at once, the next as each is acknowledged), with how far it has got for the
 * screen. Playing: the server says which file to play and how; if this game does not have it, it asks for it and it comes
 * down the music player's way (see RemoteMusic); it is then played in the player's ears through the music player's own
 * decoders and stream, fading in and, when told to stop, fading out.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class TriggerMusicClient {
    private static final Set<String> KINDS = Set.of("mp3", "ogg", "wav");
    /** Pieces of a file on their way up at once. */
    private static final int WINDOW = 4;
    /** How long to wait for a file asked for before asking again (ms). */
    private static final long ASK_AGAIN = 10_000;

    /** A file on its way up. */
    private static final class Upload {
        final String trackId, hash, title, ext;
        final byte[] data;
        final int total;
        int next, acked, inFlight;

        Upload(String trackId, String hash, String title, String ext, byte[] data) {
            this.trackId = trackId;
            this.hash = hash;
            this.title = title;
            this.ext = ext;
            this.data = data;
            this.total = Math.max(1, (data.length + MusicPackets.UP_CHUNK - 1) / MusicPackets.UP_CHUNK);
        }
    }

    private static final Map<String, Upload> UPLOADS = new HashMap<>();
    /** How far each file of the music folder has gone up, 0 to 1, by its id in the folder (only while it goes). */
    private static final Map<String, Float> PROGRESS = new ConcurrentHashMap<>();

    @Nullable
    private static TriggerNet.MusicPlay waiting;
    private static long askedAt;
    @Nullable
    private static MusicSoundInstance playing;
    private static float volume, target, fadeStep;
    private static int fadeOut;
    private static boolean stopping;
    private static int age;

    private TriggerMusicClient() {}

    // ---------------------------------------------------------------- sending a file up

    /** Whether a file of the music folder can go up: a kind the music player reads, not bigger than it passes on. */
    public static boolean sendable(MusicLibrary.Track t) {
        return KINDS.contains(t.ext.toLowerCase(Locale.ROOT)) && t.size > 0 && t.size <= MusicPackets.MAX_FILE;
    }

    /** How far the file {@code trackId} has gone up (0 to 1), or -1 when it is not going up. */
    public static float progress(String trackId) {
        Float p = PROGRESS.get(trackId);
        return p == null ? -1 : p;
    }

    /** Sends one of my music files up to the server, for the triggers. */
    public static void upload(MusicLibrary.Track t) {
        if (PROGRESS.containsKey(t.id)) {
            return;
        }
        if (!sendable(t)) {
            TriggerUi.status(Component.translatable(TriggerUi.P + "music.too_big"), false);
            return;
        }
        PROGRESS.put(t.id, 0f);
        CompletableFuture.supplyAsync(() -> {
            try {
                byte[] data = t.read();
                String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(data));
                return new Upload(t.id, hash, t.title, RemoteMusic.ext(data), data);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }, Util.backgroundExecutor()).whenComplete((u, err) -> Minecraft.getInstance().execute(() -> {
            if (err != null || u == null) {
                ArcanesOublies.LOGGER.warn("Could not read the music file {}", t.id, err);
                PROGRESS.remove(t.id);
                TriggerUi.status(Component.translatable(TriggerUi.P + "notice.music_failed", t.title), false);
                return;
            }
            UPLOADS.put(u.hash, u);
            // This game has it whole already: no need to bring it back down to play it
            RemoteMusic.keep(u.hash, u.data);
            pump(u);
        }));
    }

    private static void pump(Upload u) {
        while (u.inFlight < WINDOW && u.next < u.total) {
            int from = u.next * MusicPackets.UP_CHUNK;
            byte[] piece = Arrays.copyOfRange(u.data, from, Math.min(u.data.length, from + MusicPackets.UP_CHUNK));
            PacketDistributor.sendToServer(new TriggerNet.MusicUp(u.hash, u.title, u.ext, u.next, u.total, piece));
            u.next++;
            u.inFlight++;
        }
    }

    public static void ack(TriggerNet.MusicAck a) {
        Upload u = UPLOADS.get(a.hash());
        if (u == null) {
            return;
        }
        u.inFlight = Math.max(0, u.inFlight - 1);
        u.acked++;
        PROGRESS.put(u.trackId, Math.min(1f, u.acked / (float) u.total));
        if (!a.more()) {
            // Done (whole, already there, or refused): the server says which
            UPLOADS.remove(a.hash());
            PROGRESS.remove(u.trackId);
            return;
        }
        pump(u);
    }

    // ---------------------------------------------------------------- playing

    public static void play(TriggerNet.MusicPlay m) {
        stopNow();
        waiting = m;
        askedAt = 0;
        tryStart();
    }

    public static void stop(TriggerNet.MusicStop m) {
        waiting = null;
        int fade = m.fade() < 0 ? fadeOut : m.fade();
        if (playing == null) {
            return;
        }
        if (fade <= 0) {
            stopNow();
        } else {
            stopping = true;
            fadeStep = Math.max(.001f, volume / fade);
        }
    }

    private static void tryStart() {
        TriggerNet.MusicPlay m = waiting;
        Minecraft mc = Minecraft.getInstance();
        if (m == null || mc.player == null) {
            return;
        }
        byte[] file = RemoteMusic.file(m.hash());
        if (file == null) {
            long now = System.currentTimeMillis();
            if (now - askedAt > ASK_AGAIN) {
                askedAt = now;
                PacketDistributor.sendToServer(new TriggerNet.MusicNeed(m.hash()));
            }
            return;
        }
        waiting = null;
        try {
            MusicStream stream = new MusicStream(file, RemoteMusic.ext(file), 0, m.loop(), null);
            target = m.volume();
            volume = m.fadeIn() > 0 ? .001f : target;
            fadeStep = m.fadeIn() > 0 ? Math.max(.001f, target / m.fadeIn()) : 0;
            fadeOut = m.fadeOut();
            stopping = false;
            age = 0;
            playing = new MusicSoundInstance(mc.player, stream, volume * com.waylays.arcanes.rp.client.MusicVolume.factor(), 0);
            mc.getSoundManager().play(playing);
            if (m.title() != null && !m.title().isBlank()) {
                mc.player.displayClientMessage(Component.literal("♪ " + m.title()), true);
            }
        } catch (Exception | LinkageError e) {
            ArcanesOublies.LOGGER.warn("Could not play the trigger music {}", m.title(), e);
            playing = null;
        }
    }

    private static void stopNow() {
        if (playing != null) {
            Minecraft.getInstance().getSoundManager().stop(playing);
            playing = null;
        }
        stopping = false;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (waiting != null) {
            tryStart();
        }
        MusicSoundInstance p = playing;
        if (p == null) {
            return;
        }
        age++;
        if (age > 40 && !Minecraft.getInstance().getSoundManager().isActive(p)) {
            // Over by itself (not looping), or stopped by the game
            playing = null;
            return;
        }
        if (stopping) {
            volume -= fadeStep;
            if (volume <= 0) {
                stopNow();
                return;
            }
        } else if (volume < target) {
            volume = fadeStep <= 0 ? target : Math.min(target, volume + fadeStep);
        }
        // As loud as this player set it (their music volume key)
        p.setVolume(volume * com.waylays.arcanes.rp.client.MusicVolume.factor());
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        stopNow();
        waiting = null;
        UPLOADS.clear();
        PROGRESS.clear();
    }
}
