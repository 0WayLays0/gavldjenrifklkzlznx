package com.waylays.arcanes.rp.triggers;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.network.MusicPackets;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.ArrayList;
import java.util.List;

/**
 * The packets of the triggers' screen. The screen asks for the zones (a short line for each) or for one zone whole, and
 * sends back a zone as the game master set it, a small order on a zone (on/off, duplicate, delete, teleport, re-arm,
 * try), a try of steps not yet saved, and the music files the staff choose, a piece at a time. Everything sent to the
 * server is checked there (who sends it, then each setting: {@link Triggers}). The server sends the zones, a word for
 * the screen, and a trigger's music to play or to stop.
 */
public final class TriggerNet {
    /** The most zones listed, and music files offered, in one list for the screen. */
    static final int MAX_LISTED = 512, MAX_TRACKS = 256;
    /** What a client may send the server in one packet (vanilla's limit is 32767 bytes): a zone bigger than that is refused by the screen. */
    public static final int MAX_UP = 30000;

    private TriggerNet() {}

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> payloadType(String name) {
        return new CustomPacketPayload.Type<>(ArcanesOublies.id("trigger_" + name));
    }

    public static void register(PayloadRegistrar r) {
        r.playToServer(Ask.TYPE, Ask.CODEC, (m, c) -> c.enqueueWork(() -> server(c, p -> Triggers.ask(p, m))));
        r.playToServer(Save.TYPE, Save.CODEC, (m, c) -> c.enqueueWork(() -> server(c, p -> Triggers.saveZone(p, m))));
        r.playToServer(Op.TYPE, Op.CODEC, (m, c) -> c.enqueueWork(() -> server(c, p -> Triggers.op(p, m))));
        r.playToServer(Test.TYPE, Test.CODEC, (m, c) -> c.enqueueWork(() -> server(c, p -> Triggers.test(p, m))));
        r.playToServer(MusicUp.TYPE, MusicUp.CODEC, (m, c) -> c.enqueueWork(() -> server(c, p -> TriggerMusic.upload(p, m))));
        r.playToServer(MusicNeed.TYPE, MusicNeed.CODEC, (m, c) -> c.enqueueWork(() -> server(c, p -> TriggerMusic.request(p, m.hash()))));
        r.playToClient(State.TYPE, State.CODEC, (m, c) -> c.enqueueWork(() -> com.waylays.arcanes.rp.triggers.client.TriggerScreens.state(m)));
        r.playToClient(Detail.TYPE, Detail.CODEC, (m, c) -> c.enqueueWork(() -> com.waylays.arcanes.rp.triggers.client.TriggerScreens.detail(m)));
        r.playToClient(Notice.TYPE, Notice.CODEC, (m, c) -> c.enqueueWork(() -> com.waylays.arcanes.rp.triggers.client.TriggerScreens.notice(m)));
        r.playToClient(MusicAck.TYPE, MusicAck.CODEC, (m, c) -> c.enqueueWork(() -> com.waylays.arcanes.rp.triggers.client.TriggerMusicClient.ack(m)));
        r.playToClient(MusicPlay.TYPE, MusicPlay.CODEC, (m, c) -> c.enqueueWork(() -> com.waylays.arcanes.rp.triggers.client.TriggerMusicClient.play(m)));
        r.playToClient(MusicStop.TYPE, MusicStop.CODEC, (m, c) -> c.enqueueWork(() -> com.waylays.arcanes.rp.triggers.client.TriggerMusicClient.stop(m)));
    }

    private static void server(IPayloadContext c, java.util.function.Consumer<ServerPlayer> handle) {
        if (c.player() instanceof ServerPlayer p) {
            handle.accept(p);
        }
    }

    /** How many bytes {@code payload} takes once written (the screen checks a zone fits in one packet before sending it). */
    public static int size(Save payload) {
        FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.buffer());
        try {
            Save.CODEC.encode(b, payload);
            return b.readableBytes();
        } finally {
            b.release();
        }
    }

    // ---------------------------------------------------------------- what the server keeps, in short

    /** A zone in a line of the list: where, whether on, how often, how many steps and of which kinds (the first few, by id). */
    public record Summary(String name, String dim, BlockPos min, BlockPos max, boolean enabled, String mode, int every, int actions,
                          String kinds, boolean spent, String who) {
        public static Summary of(TriggerZone z) {
            StringBuilder k = new StringBuilder();
            for (int i = 0; i < Math.min(6, z.actions.size()); i++) {
                k.append(i == 0 ? "" : ",").append(z.actions.get(i).kind);
            }
            return new Summary(z.name, z.dim.location().toString(), z.min, z.max, z.enabled, z.mode, z.every, z.actions.size(), k.toString(),
                    z.spent(), z.who);
        }

        void write(FriendlyByteBuf b) {
            b.writeUtf(name, TriggerZone.NAME_MAX);
            b.writeUtf(dim, 128);
            b.writeBlockPos(min);
            b.writeBlockPos(max);
            b.writeBoolean(enabled);
            b.writeUtf(mode, 16);
            b.writeVarInt(every);
            b.writeVarInt(actions);
            b.writeUtf(kinds, 256);
            b.writeBoolean(spent);
            b.writeUtf(who, 16);
        }

        static Summary read(FriendlyByteBuf b) {
            return new Summary(b.readUtf(TriggerZone.NAME_MAX), b.readUtf(128), b.readBlockPos(), b.readBlockPos(), b.readBoolean(), b.readUtf(16),
                    b.readVarInt(), b.readVarInt(), b.readUtf(256), b.readBoolean(), b.readUtf(16));
        }
    }

    /** A music file kept on the server for the triggers: the SHA-1 of its bytes, its title, its kind (mp3, ogg, wav), its size. */
    public record Track(String hash, String title, String ext, int size) {
        void write(FriendlyByteBuf b) {
            b.writeUtf(hash, 40);
            b.writeUtf(title, 160);
            b.writeUtf(ext, 8);
            b.writeVarInt(size);
        }

        static Track read(FriendlyByteBuf b) {
            return new Track(b.readUtf(40), b.readUtf(160), b.readUtf(8), b.readVarInt());
        }
    }

    // ---------------------------------------------------------------- client to server

    /** The screen asks for the zones ({@code zone} empty: opens the list) or for one zone whole (to open its page). */
    public record Ask(String zone) implements CustomPacketPayload {
        public static final Type<Ask> TYPE = payloadType("ask");
        public static final StreamCodec<FriendlyByteBuf, Ask> CODEC = CustomPacketPayload.codec((m, b) -> b.writeUtf(m.zone, TriggerZone.NAME_MAX),
                b -> new Ask(b.readUtf(TriggerZone.NAME_MAX)));

        @Override
        public Type<Ask> type() {
            return TYPE;
        }
    }

    /** A zone as the game master set it, replacing the one called {@code original} (empty: a new zone). */
    public record Save(String original, TriggerZone zone) implements CustomPacketPayload {
        public static final Type<Save> TYPE = payloadType("save");
        public static final StreamCodec<FriendlyByteBuf, Save> CODEC = CustomPacketPayload.codec((m, b) -> {
            b.writeUtf(m.original, TriggerZone.NAME_MAX);
            m.zone.write(b);
        }, b -> new Save(b.readUtf(TriggerZone.NAME_MAX), TriggerZone.read(b)));

        @Override
        public Type<Save> type() {
            return TYPE;
        }
    }

    /**
     * A small order on the zone {@code zone}: "toggle" (on or off), "duplicate", "delete", "teleport" (to its middle),
     * "reset" (it goes off again), "test" (now, on the one who asks, whatever its conditions); or, for no zone in
     * particular, "create" (a new zone around the one who asks), "show" ({@code arg} seconds of outlines, 0: none),
     * "me" (setting zones off in creative, or no longer), "stopall" (every step waiting, every effect and trigger music
     * stopped), "music_delete" (the music file {@code zone} names, if no zone plays it).
     */
    public record Op(String zone, String op, int arg) implements CustomPacketPayload {
        public static final Type<Op> TYPE = payloadType("op");
        public static final StreamCodec<FriendlyByteBuf, Op> CODEC = CustomPacketPayload.codec((m, b) -> {
            b.writeUtf(m.zone, 64);
            b.writeUtf(m.op, 16);
            b.writeVarInt(m.arg);
        }, b -> new Op(b.readUtf(64), b.readUtf(16), b.readVarInt()));

        @Override
        public Type<Op> type() {
            return TYPE;
        }
    }

    /** Try a zone's steps as set on the screen (saved or not) on oneself: all of them in order ({@code only} -1), or one. */
    public record Test(TriggerZone zone, int only) implements CustomPacketPayload {
        public static final Type<Test> TYPE = payloadType("test");
        public static final StreamCodec<FriendlyByteBuf, Test> CODEC = CustomPacketPayload.codec((m, b) -> {
            m.zone.write(b);
            b.writeVarInt(m.only + 1);
        }, b -> new Test(TriggerZone.read(b), b.readVarInt() - 1));

        @Override
        public Type<Test> type() {
            return TYPE;
        }
    }

    /** A piece ({@code index} of {@code total}) of a music file a game master sends for the triggers. */
    public record MusicUp(String hash, String title, String ext, int index, int total, byte[] data) implements CustomPacketPayload {
        public static final Type<MusicUp> TYPE = payloadType("music_up");
        public static final StreamCodec<FriendlyByteBuf, MusicUp> CODEC = CustomPacketPayload.codec((m, b) -> {
            b.writeUtf(m.hash, 40);
            b.writeUtf(m.title.length() > 160 ? m.title.substring(0, 160) : m.title, 160);
            b.writeUtf(m.ext, 8);
            b.writeVarInt(m.index);
            b.writeVarInt(m.total);
            b.writeByteArray(m.data);
        }, b -> new MusicUp(b.readUtf(40), b.readUtf(160), b.readUtf(8), b.readVarInt(), b.readVarInt(), b.readByteArray(MusicPackets.UP_CHUNK)));

        @Override
        public Type<MusicUp> type() {
            return TYPE;
        }
    }

    /** A player was told to play a trigger's music they have not got: the server sends it the music player's way. */
    public record MusicNeed(String hash) implements CustomPacketPayload {
        public static final Type<MusicNeed> TYPE = payloadType("music_need");
        public static final StreamCodec<FriendlyByteBuf, MusicNeed> CODEC = CustomPacketPayload.codec((m, b) -> b.writeUtf(m.hash, 40),
                b -> new MusicNeed(b.readUtf(40)));

        @Override
        public Type<MusicNeed> type() {
            return TYPE;
        }
    }

    // ---------------------------------------------------------------- server to client

    /**
     * The zones in short and the music files the triggers can play; {@code open}: open the list (else only bring an open
     * screen up to date); whether the zones are being shown to this game master, and whether they set them off in creative.
     */
    public record State(List<Summary> zones, List<Track> music, boolean open, boolean showing, boolean tester) implements CustomPacketPayload {
        public static final Type<State> TYPE = payloadType("state");
        public static final StreamCodec<FriendlyByteBuf, State> CODEC = CustomPacketPayload.codec((m, b) -> {
            int n = Math.min(MAX_LISTED, m.zones.size());
            b.writeVarInt(n);
            for (int i = 0; i < n; i++) {
                m.zones.get(i).write(b);
            }
            int t = Math.min(MAX_TRACKS, m.music.size());
            b.writeVarInt(t);
            for (int i = 0; i < t; i++) {
                m.music.get(i).write(b);
            }
            b.writeBoolean(m.open);
            b.writeBoolean(m.showing);
            b.writeBoolean(m.tester);
        }, b -> {
            int n = b.readVarInt();
            if (n < 0 || n > MAX_LISTED) {
                throw new IllegalArgumentException("a list of " + n + " zones");
            }
            List<Summary> zones = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                zones.add(Summary.read(b));
            }
            int t = b.readVarInt();
            if (t < 0 || t > MAX_TRACKS) {
                throw new IllegalArgumentException("a list of " + t + " music files");
            }
            List<Track> music = new ArrayList<>(t);
            for (int i = 0; i < t; i++) {
                music.add(Track.read(b));
            }
            return new State(zones, music, b.readBoolean(), b.readBoolean(), b.readBoolean());
        });

        @Override
        public Type<State> type() {
            return TYPE;
        }
    }

    /** One zone whole, to open (or bring up to date) its page. */
    public record Detail(TriggerZone zone) implements CustomPacketPayload {
        public static final Type<Detail> TYPE = payloadType("detail");
        public static final StreamCodec<FriendlyByteBuf, Detail> CODEC = CustomPacketPayload.codec((m, b) -> m.zone.write(b), b -> new Detail(TriggerZone.read(b)));

        @Override
        public Type<Detail> type() {
            return TYPE;
        }
    }

    /** A word for the game master's screen: the translation key, what goes in it, and whether it went well. */
    public record Notice(String key, String arg, boolean ok) implements CustomPacketPayload {
        public static final Type<Notice> TYPE = payloadType("notice");
        public static final StreamCodec<FriendlyByteBuf, Notice> CODEC = CustomPacketPayload.codec((m, b) -> {
            b.writeUtf(m.key, 128);
            b.writeUtf(m.arg.length() > 200 ? m.arg.substring(0, 200) : m.arg, 200);
            b.writeBoolean(m.ok);
        }, b -> new Notice(b.readUtf(128), b.readUtf(200), b.readBoolean()));

        @Override
        public Type<Notice> type() {
            return TYPE;
        }
    }

    /** The server got a piece of a music file sent up: the next may go ({@code more}), or no more of it is wanted. */
    public record MusicAck(String hash, boolean more) implements CustomPacketPayload {
        public static final Type<MusicAck> TYPE = payloadType("music_ack");
        public static final StreamCodec<FriendlyByteBuf, MusicAck> CODEC = CustomPacketPayload.codec((m, b) -> {
            b.writeUtf(m.hash, 40);
            b.writeBoolean(m.more);
        }, b -> new MusicAck(b.readUtf(40), b.readBoolean()));

        @Override
        public Type<MusicAck> type() {
            return TYPE;
        }
    }

    /**
     * Play a trigger's music in this player's ears: the file's hash, its title, how loud (0 to 1), whether it loops, and
     * its fades in and out, in ticks.
     */
    public record MusicPlay(String hash, String title, float volume, boolean loop, int fadeIn, int fadeOut) implements CustomPacketPayload {
        public static final Type<MusicPlay> TYPE = payloadType("music_play");
        public static final StreamCodec<FriendlyByteBuf, MusicPlay> CODEC = CustomPacketPayload.codec((m, b) -> {
            b.writeUtf(m.hash, 40);
            b.writeUtf(m.title.length() > 160 ? m.title.substring(0, 160) : m.title, 160);
            b.writeFloat(m.volume);
            b.writeBoolean(m.loop);
            b.writeVarInt(m.fadeIn);
            b.writeVarInt(m.fadeOut);
        }, b -> new MusicPlay(b.readUtf(40), b.readUtf(160), Math.max(0, Math.min(1, b.readFloat())), b.readBoolean(),
                Math.max(0, Math.min(1200, b.readVarInt())), Math.max(0, Math.min(1200, b.readVarInt()))));

        @Override
        public Type<MusicPlay> type() {
            return TYPE;
        }
    }

    /** Stop the trigger's music, fading out over {@code fade} ticks (-1: the fade it was started with). */
    public record MusicStop(int fade) implements CustomPacketPayload {
        public static final Type<MusicStop> TYPE = payloadType("music_stop");
        public static final StreamCodec<FriendlyByteBuf, MusicStop> CODEC = CustomPacketPayload.codec((m, b) -> b.writeVarInt(m.fade + 1),
                b -> new MusicStop(Math.max(-1, Math.min(1200, b.readVarInt() - 1))));

        @Override
        public Type<MusicStop> type() {
            return TYPE;
        }
    }
}
