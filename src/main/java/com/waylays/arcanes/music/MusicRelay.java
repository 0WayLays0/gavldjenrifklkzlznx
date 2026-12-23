package com.waylays.arcanes.music;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.network.MusicPackets;
import com.waylays.arcanes.rp.RpConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * The server side of the music player: who plays what, where, to whom it carries. A player's music stays where they set it
 * off, wherever they go then, and is heard by the players within its range of there (in the same world); those who have not got its file ask for it, the server asks the player playing
 * it to send it up (once), keeps it a while (a few files at most, the oldest let go first) and passes it on to them a
 * piece at a time. Pieces go no faster than the config's rate ({@link RpConfig#MUSIC_RATE}), and only a few to a player
 * before they say they got them ({@link MusicPackets#DOWN_WINDOW}): the game's own packets never wait behind a file.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class MusicRelay {
    private static final Pattern HASH = Pattern.compile("[0-9a-f]{40}");
    /** How much the server keeps of the files it was sent. */
    private static final long CACHE_BYTES = 96L * 1024 * 1024;
    /** A listener hears it from this far past its range, and stops hearing it a little farther. */
    private static final double HEAR_MARGIN = 4, LOSE_MARGIN = 12;
    /** A file sent up that has stopped coming for this long (ms) is asked for again, when someone wants it. */
    private static final long UPLOAD_STALLED = 5000;

    /** A player's music: what, where, how loud, how far, since when (server time, ms), and who hears it now. */
    private static final class Playing {
        ResourceKey<Level> world;
        Vec3 at;
        String hash;
        String title;
        float volume;
        int range;
        boolean loop;
        long startedAt;
        int lengthMs;
        int size;
        final Set<UUID> listeners = new HashSet<>();

        /** Whether {@code l} is within its range, or {@code margin} past it. */
        boolean carriesTo(Player l, double margin) {
            return range > 0 && l.level().dimension().equals(world) && l.position().distanceToSqr(at) <= (range + margin) * (range + margin);
        }
    }

    /** A file being sent up, or kept. */
    private static final class Stored {
        final byte[][] pieces;
        int received;
        long lastUsed = System.currentTimeMillis();
        /** When its last piece came up (or it was asked for). */
        long lastPiece = System.currentTimeMillis();
        final Set<UUID> waiting = new HashSet<>();

        Stored(int total) {
            this.pieces = new byte[total][];
        }

        boolean complete() {
            return received == pieces.length;
        }

        long bytes() {
            long n = 0;
            for (byte[] p : pieces) {
                n += p == null ? 0 : p.length;
            }
            return n;
        }
    }

    /** A file on its way down to a player: the next piece to send. */
    private static final class Down {
        final String hash;
        int next;

        Down(String hash) {
            this.hash = hash;
        }
    }

    /** The files on their way down to one player, one after the other, and how many pieces they have not yet said they got. */
    private static final class Downloads {
        final ArrayDeque<Down> files = new ArrayDeque<>();
        int unanswered;
    }

    private static final Map<UUID, Playing> PLAYING = new HashMap<>();
    private static final Map<String, Stored> STORED = new LinkedHashMap<>(16, .75f, true);
    private static final Map<String, UUID> UPLOADER = new HashMap<>();
    private static final Map<UUID, Downloads> DOWN = new LinkedHashMap<>();
    /** How much may still go down (bytes): the rate's share of each tick, saved up for a few ticks at most. */
    private static long allowance;

    private MusicRelay() {}

    private static long now() {
        return System.currentTimeMillis();
    }

    /** Where in its track a player's music is now, ms. */
    private static int offset(Playing p) {
        long t = now() - p.startedAt;
        if (p.loop && p.lengthMs > 0) {
            t %= p.lengthMs;
        }
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, t));
    }

    /** Whether this player may use the music player: the staff only (an operator, or the level the server's config asks). */
    public static boolean allowed(Player player) {
        return player.hasPermissions(RpConfig.get(RpConfig.MUSIC_PERMISSION, 2));
    }

    /** Whether this player's music plays now (for the tests). */
    public static boolean playing(Player player) {
        return PLAYING.containsKey(player.getUUID());
    }

    /** Whether this player's music carries to {@code other} from where it is played (for the tests). */
    public static boolean carries(Player player, Player other) {
        Playing p = PLAYING.get(player.getUUID());
        return p != null && p.carriesTo(other, 0);
    }

    public static void start(ServerPlayer player, MusicPackets.Start s) {
        if (!allowed(player)) {
            // Not (or no longer) staff: what they played stops for everyone
            stop(player);
            player.displayClientMessage(Component.translatable("ui.arcanes_oublies.music.staff_only").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        begin(player, s);
    }

    /** Plays it, whoever they are (the tests start here). */
    public static void begin(ServerPlayer player, MusicPackets.Start s) {
        if (!HASH.matcher(s.hash()).matches() || !Double.isFinite(s.at().x) || !Double.isFinite(s.at().y) || !Double.isFinite(s.at().z)) {
            return;
        }
        Playing p = PLAYING.computeIfAbsent(player.getUUID(), id -> new Playing());
        boolean changed = !s.hash().equals(p.hash);
        p.hash = s.hash();
        p.title = s.title();
        p.volume = Mth.clamp(s.volume(), 0, 1);
        p.range = Mth.clamp(s.range(), 0, MusicPackets.MAX_RANGE);
        p.world = s.world();
        p.at = s.at();
        p.loop = s.loop();
        p.startedAt = now() - Math.max(0, s.offsetMs());
        p.lengthMs = Math.max(0, s.lengthMs());
        p.size = s.size();
        if (changed) {
            // A new track: everyone hearing the old one is told again, and what was still being sent up of another goes
            p.listeners.clear();
            dropUploads(player.getUUID(), s.hash());
        }
        // Whoever hears it already is told how it plays now (louder, farther, from another moment)
        MinecraftServer server = player.getServer();
        if (server != null) {
            for (UUID id : p.listeners) {
                ServerPlayer l = server.getPlayerList().getPlayer(id);
                if (l != null) {
                    PacketDistributor.sendToPlayer(l, play(player, p));
                }
            }
        }
    }

    public static void stop(ServerPlayer player) {
        Playing p = PLAYING.remove(player.getUUID());
        if (p != null) {
            halt(player.getServer(), player.getUUID(), p.listeners);
        }
    }

    private static void halt(MinecraftServer server, UUID source, Set<UUID> listeners) {
        if (server == null) {
            return;
        }
        for (UUID id : listeners) {
            ServerPlayer l = server.getPlayerList().getPlayer(id);
            if (l != null) {
                PacketDistributor.sendToPlayer(l, new MusicPackets.Halt(source));
            }
        }
    }

    private static MusicPackets.Play play(ServerPlayer source, Playing p) {
        return new MusicPackets.Play(source.getUUID(), p.hash, p.title, p.volume, p.range, p.loop, offset(p), p.lengthMs, p.world, p.at);
    }

    /** A listener asks for a file: sent from the store, or asked of the player playing it. */
    public static void request(ServerPlayer player, String hash) {
        if (!HASH.matcher(hash).matches()) {
            return;
        }
        Stored stored = STORED.get(hash);
        if (stored != null && stored.complete()) {
            stored.lastUsed = now();
            queue(player.getUUID(), hash);
            return;
        }
        // Who plays it now (and so has it)?
        ServerPlayer source = null;
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        for (Map.Entry<UUID, Playing> e : PLAYING.entrySet()) {
            if (hash.equals(e.getValue().hash)) {
                source = server.getPlayerList().getPlayer(e.getKey());
                if (source != null && e.getValue().size > MusicPackets.MAX_FILE) {
                    return;
                }
                break;
            }
        }
        if (source == null) {
            return;
        }
        if (stored == null) {
            Playing p = PLAYING.get(source.getUUID());
            int total = Math.max(1, (p.size + MusicPackets.UP_CHUNK - 1) / MusicPackets.UP_CHUNK);
            stored = new Stored(total);
            STORED.put(hash, stored);
            UPLOADER.put(hash, source.getUUID());
            PacketDistributor.sendToPlayer(source, new MusicPackets.SendUp(hash));
        } else if (now() - stored.lastPiece > UPLOAD_STALLED) {
            // Sent up before, but nothing has come for a while (its player played something else meanwhile, or another
            // plays it now): asked again of whoever plays it
            stored.lastPiece = now();
            UPLOADER.put(hash, source.getUUID());
            PacketDistributor.sendToPlayer(source, new MusicPackets.SendUp(hash));
        }
        stored.waiting.add(player.getUUID());
    }

    /**
     * A piece of a file sent up by the player playing it (kept only from them), answered either way: the next may come,
     * or none is wanted now.
     */
    public static void upload(ServerPlayer player, MusicPackets.Upload u) {
        Stored stored = STORED.get(u.hash());
        boolean theirs = stored != null && player.getUUID().equals(UPLOADER.get(u.hash()));
        if (theirs && u.total() == stored.pieces.length && u.index() >= 0 && u.index() < stored.pieces.length && stored.pieces[u.index()] == null) {
            stored.pieces[u.index()] = u.data();
            stored.received++;
            stored.lastPiece = now();
            if (stored.complete()) {
                UPLOADER.remove(u.hash());
                stored.lastUsed = now();
                for (UUID id : stored.waiting) {
                    queue(id, u.hash());
                }
                stored.waiting.clear();
                trim();
            }
        }
        PacketDistributor.sendToPlayer(player, new MusicPackets.UpGot(u.hash(), theirs && !stored.complete()));
    }

    /**
     * Sends a whole file the server already has (a zone trigger's music, kept with the world: rp/triggers/TriggerMusic)
     * down to a player the way the players' own music goes: kept a while in the same store, passed on a piece at a time,
     * no faster than the config's rate. Whoever was waiting for that file to come up from a player gets it too.
     */
    public static void serve(ServerPlayer player, String hash, byte[] file) {
        if (!HASH.matcher(hash).matches() || file.length == 0 || file.length > MusicPackets.MAX_FILE) {
            return;
        }
        Stored stored = STORED.get(hash);
        if (stored == null || !stored.complete()) {
            int total = Math.max(1, (file.length + MusicPackets.UP_CHUNK - 1) / MusicPackets.UP_CHUNK);
            Stored whole = new Stored(total);
            for (int i = 0; i < total; i++) {
                int from = i * MusicPackets.UP_CHUNK;
                whole.pieces[i] = java.util.Arrays.copyOfRange(file, from, Math.min(file.length, from + MusicPackets.UP_CHUNK));
            }
            whole.received = total;
            if (stored != null) {
                // It was being sent up by a player playing it: no need any more, and those waiting get it now
                whole.waiting.addAll(stored.waiting);
            }
            UPLOADER.remove(hash);
            STORED.put(hash, whole);
            for (UUID id : whole.waiting) {
                queue(id, hash);
            }
            whole.waiting.clear();
            trim();
            stored = whole;
        }
        stored.lastUsed = now();
        queue(player.getUUID(), hash);
    }

    /** A player got a piece passed on to them: another may go. */
    public static void got(ServerPlayer player, String hash) {
        Downloads d = DOWN.get(player.getUUID());
        if (d != null && d.unanswered > 0) {
            d.unanswered--;
        }
    }

    /** What {@code uploader} was still sending up, but for {@code keep}, will not come now: let go. */
    private static void dropUploads(UUID uploader, @javax.annotation.Nullable String keep) {
        UPLOADER.entrySet().removeIf(e -> {
            if (e.getValue().equals(uploader) && !e.getKey().equals(keep)) {
                Stored s = STORED.get(e.getKey());
                if (s != null && !s.complete()) {
                    STORED.remove(e.getKey());
                }
                return true;
            }
            return false;
        });
    }

    /** Lets the files used longest ago go, past what the server keeps. */
    private static void trim() {
        long total = 0;
        for (Stored s : STORED.values()) {
            total += s.bytes();
        }
        Iterator<Map.Entry<String, Stored>> it = STORED.entrySet().iterator();
        while (total > CACHE_BYTES && it.hasNext()) {
            Map.Entry<String, Stored> e = it.next();
            if (e.getValue().complete()) {
                total -= e.getValue().bytes();
                it.remove();
            }
        }
    }

    /** Queues a file to send down to a player (re-cut into the pieces sent to clients), unless it is on its way already. */
    private static void queue(UUID to, String hash) {
        if (!STORED.containsKey(hash)) {
            return;
        }
        Downloads d = DOWN.computeIfAbsent(to, k -> new Downloads());
        for (Down f : d.files) {
            if (f.hash.equals(hash)) {
                return;
            }
        }
        d.files.add(new Down(hash));
    }

    private static byte[] piece(Stored stored, int index) {
        int size = (int) stored.bytes();
        int from = index * MusicPackets.DOWN_CHUNK, to = Math.min(size, from + MusicPackets.DOWN_CHUNK);
        byte[] out = new byte[Math.max(0, to - from)];
        int pos = 0, off = 0;
        for (byte[] p : stored.pieces) {
            int a = Math.max(from, pos), b = Math.min(to, pos + p.length);
            if (a < b) {
                System.arraycopy(p, a - pos, out, off, b - a);
                off += b - a;
            }
            pos += p.length;
            if (pos >= to) {
                break;
            }
        }
        return out;
    }

    /**
     * Pieces of files on their way down: no faster than the config's rate for all together, and to each player no more
     * than {@link MusicPackets#DOWN_WINDOW} not yet answered; the players taken in turn, a different one first each tick.
     */
    private static void sendDown(MinecraftServer server) {
        long perTick = Math.max(64, RpConfig.get(RpConfig.MUSIC_RATE, 2048)) * 1024L / 20;
        allowance = Math.min(allowance + perTick, perTick * 4 + MusicPackets.DOWN_CHUNK);
        if (DOWN.isEmpty()) {
            return;
        }
        List<UUID> order = new ArrayList<>(DOWN.keySet());
        int first = server.getTickCount() % order.size();
        for (int i = 0; i < order.size() && allowance > 0; i++) {
            UUID id = order.get((first + i) % order.size());
            Downloads d = DOWN.get(id);
            ServerPlayer to = server.getPlayerList().getPlayer(id);
            if (to == null) {
                DOWN.remove(id);
                continue;
            }
            while (d.unanswered < MusicPackets.DOWN_WINDOW && allowance > 0 && !d.files.isEmpty()) {
                Down f = d.files.peek();
                Stored stored = STORED.get(f.hash);
                if (stored == null || !stored.complete()) {
                    d.files.poll();
                    continue;
                }
                stored.lastUsed = now();
                int size = (int) stored.bytes();
                int total = Math.max(1, (size + MusicPackets.DOWN_CHUNK - 1) / MusicPackets.DOWN_CHUNK);
                byte[] piece = piece(stored, f.next);
                PacketDistributor.sendToPlayer(to, new MusicPackets.Data(f.hash, f.next, total, piece));
                d.unanswered++;
                allowance -= Math.max(1, piece.length);
                if (++f.next >= total) {
                    d.files.poll();
                }
            }
            if (d.files.isEmpty() && d.unanswered == 0) {
                DOWN.remove(id);
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        sendDown(server);
        if (server.getTickCount() % 10 != 0) {
            return;
        }
        // Who is in range of whose music
        List<UUID> gone = new ArrayList<>();
        for (Map.Entry<UUID, Playing> e : PLAYING.entrySet()) {
            ServerPlayer source = server.getPlayerList().getPlayer(e.getKey());
            Playing p = e.getValue();
            if (source == null) {
                gone.add(e.getKey());
                continue;
            }
            if (!p.loop && p.lengthMs > 0 && now() - p.startedAt > p.lengthMs + 3000L) {
                // Over, and the player has not started anything else
                halt(server, e.getKey(), p.listeners);
                gone.add(e.getKey());
                continue;
            }
            for (ServerPlayer l : server.getPlayerList().getPlayers()) {
                if (l == source) {
                    continue;
                }
                // From where the music is played, not from the player who set it off
                boolean hears = p.listeners.contains(l.getUUID());
                if (!hears && p.carriesTo(l, HEAR_MARGIN)) {
                    p.listeners.add(l.getUUID());
                    PacketDistributor.sendToPlayer(l, play(source, p));
                } else if (hears && !p.carriesTo(l, LOSE_MARGIN)) {
                    p.listeners.remove(l.getUUID());
                    PacketDistributor.sendToPlayer(l, new MusicPackets.Halt(e.getKey()));
                }
            }
        }
        gone.forEach(PLAYING::remove);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            stop(player);
            for (Playing p : PLAYING.values()) {
                p.listeners.remove(player.getUUID());
            }
            DOWN.remove(player.getUUID());
            // A file they were sending up will not come now
            dropUploads(player.getUUID(), null);
        }
    }

    /** A player gone to another world, or back from the dead, is told again of the music around them (their own stays where it is). */
    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        tellAgain(event.getEntity());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        tellAgain(event.getEntity());
    }

    private static void tellAgain(Player player) {
        for (Map.Entry<UUID, Playing> e : PLAYING.entrySet()) {
            if (e.getValue().listeners.remove(player.getUUID()) && player instanceof ServerPlayer l) {
                PacketDistributor.sendToPlayer(l, new MusicPackets.Halt(e.getKey()));
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        PLAYING.clear();
        STORED.clear();
        UPLOADER.clear();
        DOWN.clear();
        allowance = 0;
    }
}
