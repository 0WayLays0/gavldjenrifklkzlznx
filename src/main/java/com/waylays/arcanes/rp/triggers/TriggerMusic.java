package com.waylays.arcanes.rp.triggers;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.music.MusicRelay;
import com.waylays.arcanes.network.MusicPackets;
import net.minecraft.Util;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

/**
 * The staff's own music for the zone triggers (MP3, OGG, WAV from their music player's folder). A game master picks a
 * file on the triggers' screen; their game sends it up a piece at a time (checked: staff only, a file of the kinds the
 * music player reads, no bigger than the music player passes on, a bounded number and total size on the server). Whole
 * and checked against its hash, it is written in the world's folder ({@code arcanes_oublies/declencheurs_musique}), so
 * that a zone plays it long after the game master has left. When a zone plays it, each player who has not got the file
 * asks for it, and it goes down to them through the music player's own path (music/MusicRelay#serve): same pieces,
 * same rate, same store; their game plays it with the music player's decoders.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class TriggerMusic {
    /** How many files the server keeps for the triggers, and how much in all. */
    static final int MAX_FILES = 64;
    static final long MAX_TOTAL = 512L * 1024 * 1024;
    /** How many files may be on their way up at once, and how long one may stall before it is dropped (ms). */
    private static final int MAX_UPLOADS = 4;
    private static final long UPLOAD_STALLED = 60_000;
    /** How much of the files read from the disk is kept at hand. */
    private static final long CACHE_BYTES = 64L * 1024 * 1024;
    private static final Pattern HASH = Pattern.compile("[0-9a-f]{40}");
    public static final Set<String> KINDS = Set.of("mp3", "ogg", "wav");

    /** A file on its way up. */
    private static final class Upload {
        final UUID from;
        final String title, ext;
        final byte[][] pieces;
        int received;
        long last = System.currentTimeMillis();

        Upload(UUID from, String title, String ext, int total) {
            this.from = from;
            this.title = title;
            this.ext = ext;
            this.pieces = new byte[total][];
        }
    }

    private static final Map<String, Upload> UPLOADS = new HashMap<>();
    private static final LinkedHashMap<String, byte[]> CACHE = new LinkedHashMap<>(16, .75f, true);
    private static final Set<String> READING = new HashSet<>();
    private static final Map<String, Set<UUID>> WAITING = new HashMap<>();
    /** The music each player was told to play (only those may be asked for, besides by the staff). */
    private static final Map<UUID, Set<String>> OFFERED = new HashMap<>();
    /** The zone whose music a player hears and which stops it when they walk out of it. */
    private static final Map<UUID, String> STOPS_ON_LEAVING = new HashMap<>();

    private TriggerMusic() {}

    static Path folder(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("arcanes_oublies").resolve("declencheurs_musique");
    }

    private static Path file(MinecraftServer server, TriggerNet.Track t) {
        return folder(server).resolve(t.hash() + "." + t.ext());
    }

    private static long stored(Triggers t) {
        long n = 0;
        for (TriggerNet.Track tr : t.music.values()) {
            n += tr.size();
        }
        return n;
    }

    // ---------------------------------------------------------------- sent up by a game master

    public static void upload(ServerPlayer p, TriggerNet.MusicUp u) {
        boolean more = accept(p, u);
        PacketDistributor.sendToPlayer(p, new TriggerNet.MusicAck(u.hash(), more));
    }

    /** Takes a piece; whether the next may come. */
    private static boolean accept(ServerPlayer p, TriggerNet.MusicUp u) {
        Triggers t = Triggers.get(p.server);
        String hash = u.hash();
        if (!Triggers.allowed(p)) {
            if (u.index() == 0) {
                Triggers.notice(p, "notice.refused", "", false);
            }
            return false;
        }
        if (!HASH.matcher(hash).matches() || !KINDS.contains(u.ext())) {
            return false;
        }
        if (t.music.containsKey(hash)) {
            // Already here (sent by someone before): nothing more to send
            return false;
        }
        int most = MusicPackets.MAX_FILE / MusicPackets.UP_CHUNK + 1;
        if (u.total() <= 0 || u.total() > most || u.index() < 0 || u.index() >= u.total()) {
            return false;
        }
        Upload up = UPLOADS.get(hash);
        if (up == null) {
            long incoming = (long) u.total() * MusicPackets.UP_CHUNK;
            if (t.music.size() >= MAX_FILES || UPLOADS.size() >= MAX_UPLOADS || stored(t) + incoming > MAX_TOTAL) {
                Triggers.notice(p, "notice.music_full", String.valueOf(MAX_FILES), false);
                return false;
            }
            up = new Upload(p.getUUID(), TriggerActions.text(u.title(), 160), u.ext(), u.total());
            UPLOADS.put(hash, up);
        }
        if (!up.from.equals(p.getUUID()) || up.pieces.length != u.total()) {
            return false;
        }
        if (up.pieces[u.index()] == null) {
            up.pieces[u.index()] = u.data();
            up.received++;
        }
        up.last = System.currentTimeMillis();
        if (up.received < up.pieces.length) {
            return true;
        }
        UPLOADS.remove(hash);
        finish(p, hash, up);
        return false;
    }

    /** All its pieces are in: checked, written with the world, and listed for the triggers. */
    private static void finish(ServerPlayer p, String hash, Upload up) {
        int size = 0;
        for (byte[] piece : up.pieces) {
            size += piece.length;
        }
        if (size <= 0 || size > MusicPackets.MAX_FILE) {
            Triggers.notice(p, "notice.music_failed", up.title, false);
            return;
        }
        byte[] data = new byte[size];
        int at = 0;
        for (byte[] piece : up.pieces) {
            System.arraycopy(piece, 0, data, at, piece.length);
            at += piece.length;
        }
        try {
            if (!HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(data)).equals(hash)) {
                Triggers.notice(p, "notice.music_failed", up.title, false);
                return;
            }
        } catch (Exception e) {
            return;
        }
        MinecraftServer server = p.server;
        TriggerNet.Track track = new TriggerNet.Track(hash, up.title.isBlank() ? hash.substring(0, 8) : up.title, up.ext, size);
        Path f = file(server, track);
        UUID who = p.getUUID();
        CompletableFuture.runAsync(() -> {
            try {
                Files.createDirectories(f.getParent());
                Files.write(f, data);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }, Util.backgroundExecutor()).whenComplete((v, err) -> server.execute(() -> {
            ServerPlayer gm = server.getPlayerList().getPlayer(who);
            if (err != null) {
                ArcanesOublies.LOGGER.warn("Could not keep the trigger music {} in {}", track.title(), f, err);
                if (gm != null) {
                    Triggers.notice(gm, "notice.music_failed", track.title(), false);
                }
                return;
            }
            Triggers t = Triggers.get(server);
            t.music.put(hash, track);
            t.setDirty();
            remember(hash, data);
            if (gm != null) {
                Triggers.notice(gm, "notice.music_received", track.title(), true);
                Triggers.sendState(gm, false);
            }
        }));
    }

    // ---------------------------------------------------------------- sent down to the players

    /** A player asks for a trigger's music they were told to play: read from the world's folder if need be, then sent. */
    public static void request(ServerPlayer p, String hash) {
        Triggers t = Triggers.get(p.server);
        TriggerNet.Track track = t.music.get(hash);
        if (track == null || !(OFFERED.getOrDefault(p.getUUID(), Set.of()).contains(hash) || Triggers.allowed(p))) {
            return;
        }
        byte[] kept = CACHE.get(hash);
        if (kept != null) {
            MusicRelay.serve(p, hash, kept);
            return;
        }
        WAITING.computeIfAbsent(hash, k -> new HashSet<>()).add(p.getUUID());
        if (!READING.add(hash)) {
            return;
        }
        MinecraftServer server = p.server;
        Path f = file(server, track);
        CompletableFuture.supplyAsync(() -> {
            try {
                return Files.readAllBytes(f);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }, Util.backgroundExecutor()).whenComplete((bytes, err) -> server.execute(() -> {
            READING.remove(hash);
            Set<UUID> waiting = WAITING.remove(hash);
            if (err != null || bytes == null) {
                ArcanesOublies.LOGGER.warn("Could not read the trigger music {} from {}", track.title(), f, err);
                return;
            }
            remember(hash, bytes);
            if (waiting != null) {
                for (UUID id : waiting) {
                    ServerPlayer l = server.getPlayerList().getPlayer(id);
                    if (l != null) {
                        MusicRelay.serve(l, hash, bytes);
                    }
                }
            }
        }));
    }

    private static void remember(String hash, byte[] data) {
        CACHE.put(hash, data);
        long total = 0;
        for (byte[] b : CACHE.values()) {
            total += b.length;
        }
        Iterator<Map.Entry<String, byte[]>> it = CACHE.entrySet().iterator();
        while (total > CACHE_BYTES && it.hasNext()) {
            Map.Entry<String, byte[]> e = it.next();
            if (!e.getKey().equals(hash)) {
                total -= e.getValue().length;
                it.remove();
            }
        }
    }

    // ---------------------------------------------------------------- what the zones do with it

    /** Plays the music of the step {@code a} of zone {@code z} to these players; false if the server has not got its file (yet). */
    static boolean play(TriggerZone z, Collection<ServerPlayer> who, TriggerAction a) {
        if (who.isEmpty()) {
            return true;
        }
        MinecraftServer server = who.iterator().next().server;
        TriggerNet.Track track = Triggers.get(server).music.get(a.get("piste"));
        if (track == null) {
            return false;
        }
        float volume = (float) Math.max(0, Math.min(1, a.number("volume", 80) / 100));
        int in = (int) Math.round(a.number("fondu_entree", 2) * 20), out = (int) Math.round(a.number("fondu_sortie", 2) * 20);
        String title = a.get("titre_piste").isBlank() ? track.title() : a.get("titre_piste");
        for (ServerPlayer p : who) {
            OFFERED.computeIfAbsent(p.getUUID(), k -> new HashSet<>()).add(track.hash());
            PacketDistributor.sendToPlayer(p, new TriggerNet.MusicPlay(track.hash(), title, volume, a.flag("boucle"), in, out));
            if (a.flag("arret_sortie") && !z.name.isEmpty()) {
                STOPS_ON_LEAVING.put(p.getUUID(), z.name);
            } else {
                STOPS_ON_LEAVING.remove(p.getUUID());
            }
        }
        return true;
    }

    /** Stops the triggers' music for these players, fading out over {@code fade} ticks (-1: the fade it was started with). */
    static void stop(Collection<ServerPlayer> who, int fade) {
        for (ServerPlayer p : who) {
            STOPS_ON_LEAVING.remove(p.getUUID());
            PacketDistributor.sendToPlayer(p, new TriggerNet.MusicStop(fade));
        }
    }

    // ---------------------------------------------------------------- for others than the zones (an incursion's music)

    /** The music files kept on the server (sent from the triggers' screen), by their hash. */
    public static java.util.Map<String, TriggerNet.Track> tracks(MinecraftServer server) {
        return java.util.Collections.unmodifiableMap(Triggers.get(server).music);
    }

    /**
     * Plays the kept file {@code hash} to these players (each may then ask for it, as for a zone's music), at
     * {@code volume} (0 to 1), looped or not, fading in and out over these ticks; false if the server has not got it.
     */
    public static boolean playTo(Collection<ServerPlayer> who, String hash, float volume, boolean loop, int fadeIn, int fadeOut) {
        if (who.isEmpty()) {
            return true;
        }
        TriggerNet.Track track = Triggers.get(who.iterator().next().server).music.get(hash);
        if (track == null) {
            return false;
        }
        for (ServerPlayer p : who) {
            OFFERED.computeIfAbsent(p.getUUID(), k -> new HashSet<>()).add(track.hash());
            STOPS_ON_LEAVING.remove(p.getUUID());
            PacketDistributor.sendToPlayer(p, new TriggerNet.MusicPlay(track.hash(), track.title(), volume, loop, fadeIn, fadeOut));
        }
        return true;
    }

    /** Stops the music for these players, fading out over {@code fade} ticks. */
    public static void stopFor(Collection<ServerPlayer> who, int fade) {
        stop(who, fade);
    }

    /** A player walked out of the zone {@code zone}: the music it set off for them stops, if it was to. */
    static void left(ServerPlayer p, String zone) {
        if (zone.equals(STOPS_ON_LEAVING.get(p.getUUID()))) {
            STOPS_ON_LEAVING.remove(p.getUUID());
            PacketDistributor.sendToPlayer(p, new TriggerNet.MusicStop(-1));
        }
    }

    /** Forgets a file kept for the triggers (the screen checks first that no zone plays it). */
    static void delete(MinecraftServer server, String hash) {
        Triggers t = Triggers.get(server);
        TriggerNet.Track track = t.music.remove(hash);
        if (track == null) {
            return;
        }
        t.setDirty();
        CACHE.remove(hash);
        Path f = file(server, track);
        CompletableFuture.runAsync(() -> {
            try {
                Files.deleteIfExists(f);
            } catch (IOException e) {
                ArcanesOublies.LOGGER.warn("Could not delete the trigger music {}", f, e);
            }
        }, Util.backgroundExecutor());
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 40 == 0 && !UPLOADS.isEmpty()) {
            long now = System.currentTimeMillis();
            UPLOADS.values().removeIf(u -> now - u.last > UPLOAD_STALLED);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        UPLOADS.values().removeIf(u -> u.from.equals(id));
        OFFERED.remove(id);
        STOPS_ON_LEAVING.remove(id);
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        UPLOADS.clear();
        CACHE.clear();
        READING.clear();
        WAITING.clear();
        OFFERED.clear();
        STOPS_ON_LEAVING.clear();
    }
}
