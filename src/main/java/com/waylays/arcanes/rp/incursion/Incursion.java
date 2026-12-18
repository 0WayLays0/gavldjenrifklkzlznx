package com.waylays.arcanes.rp.incursion;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * An incursion (game masters, {@code /incursion}): another Earth (or two) appears in the sky and comes down on this one,
 * as two universes collide. It is told like a film, and it is not only in the sky:
 * <ol>
 * <li>a minute of warning signs: the sun faltering, stars by day, the ground rumbling;</li>
 * <li>its reveal (the camera turned up to it, the film's bands, its title), then its coming: already enormous, it grows
 * faster and faster until it fills the sky; its crust splits, its cities burn, its air and its seas are torn off it; a
 * storm gathers over our sky, which tears open (our own world seen upside down through the tears); countdowns on the
 * screen; its shadow comes over the ground; the picture graded like a film. In the world ({@link IncursionWorld}):
 * burning meteors trailing fire and smoke, blasting craters; lightning striking the ground; gravity going wrong; animals
 * fleeing; a rain of burning stones at the end;</li>
 * <li>{@code /incursion impact}: the last seconds slowed (the world itself slows down, filmed from in front of the
 * players), the music cut, silence, the screen breaking into shards, the strike, and the white, which stays (the end's
 * words typed in it, {@code /incursion fin}) while everything round the players (150 blocks) is razed;</li>
 * <li>{@code /incursion stop}: everyone wakes up from the white, blurred, the sounds muffled, under falling ashes; then
 * all is as it was (but razed).</li>
 * </ol>
 * No one is ever killed by it (everyone is hurt, never below half a heart). {@code /incursion stop} before the impact
 * makes it fade away.
 * <ul>
 * <li>{@code /incursion lancer [minutes] [mondes] [rouge|vert]}: where the game master looks (its height in the sky
 * fixed); how long it takes to come as near as it will after its warning signs (10 minutes if not given, 1 to 120); one
 * other world or two (side by side, as when two universes at once come down on this one); red (the sky of the colliding
 * worlds) or green (a sorcerer's light).</li>
 * <li>{@code /incursion impact}, {@code /incursion stop}, {@code /incursion musique [piste|aucune]},
 * {@code /incursion fin [texte|aucune]} (the end's words; "|" between sentences).</li>
 * </ul>
 * Seen by everyone in the dimension it was started in; kept with the world (it goes on after a restart), sent to every
 * player who arrives. Each player's screen works out where it is at from the game's time, so all see it alike.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class Incursion {
    /**
     * Ticks: the warning signs before it shows (the sun flickering, stars by day, the ground rumbling); its fade in; the
     * fade out after a stop before the impact; after /incursion impact, the slowed last seconds (RUSH: the world itself
     * slowed down, more and more), then the silence (HUSH), then the strike and its white, which lasts until the game
     * master's stop (its first WHITE ticks for the razing and the end's words); after that stop, the waking up (WAKE).
     */
    public static final int PRELUDE = 1200, FADE_IN = 200, FADE_OUT = 200, RUSH = 80, HUSH = 40, STRIKE = RUSH + HUSH, WHITE = 800, WAKE = 400;
    /** The longest end's words kept. */
    public static final int ENDING_MAX = 400;
    public static final int RED = 0, GREEN = 1;
    public static final State NONE = new State(false, "", 0, 1, 0, 0, 0, 1, RED, "", "");

    private Incursion() {}

    /**
     * Where an incursion is at: whether there is one, its dimension, when it started and how long it takes to come
     * (ticks of the game's time), where it is (the yaw it appeared at), when its impact or its stop was called (0: not),
     * how many worlds come (1 or 2), its colour ({@link #RED} or {@link #GREEN}) and the words written in the white at
     * its end ("" for the default ones; "|" between sentences), and its chosen one (a player's id, "" for none: see
     * {@link com.waylays.arcanes.rp.incursion.elu.Elu}).
     */
    public record State(boolean on, String dimension, long start, int duration, float yaw, long impact, long stop, int worlds, int style, String ending,
                        String elu)
            implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(ArcanesOublies.id("incursion"));
        public static final StreamCodec<FriendlyByteBuf, State> CODEC = CustomPacketPayload.codec((s, b) -> {
            b.writeBoolean(s.on);
            b.writeUtf(s.dimension, 256);
            b.writeLong(s.start);
            b.writeVarInt(s.duration);
            b.writeFloat(s.yaw);
            b.writeLong(s.impact);
            b.writeLong(s.stop);
            b.writeVarInt(s.worlds);
            b.writeVarInt(s.style);
            b.writeUtf(s.ending, ENDING_MAX * 4);
            b.writeUtf(s.elu, 64);
        }, b -> new State(b.readBoolean(), b.readUtf(256), b.readLong(), Math.max(1, b.readVarInt()), b.readFloat(), b.readLong(), b.readLong(),
                Math.max(1, Math.min(2, b.readVarInt())), Math.max(0, Math.min(1, b.readVarInt())), b.readUtf(ENDING_MAX * 4), b.readUtf(64)));

        @Override
        public Type<State> type() {
            return TYPE;
        }

        /** Whether it is over at game time {@code now}: only once stopped and faded (after an impact: once woken up from its white). */
        public boolean over(long now) {
            return !on || stop > 0 && now > stop + (impact > 0 ? WAKE : FADE_OUT);
        }

        /** The game time its planet shows from (after the warning signs). */
        public long reveal() {
            return start + PRELUDE;
        }

        /** 0 to 1: how far it has come at game time {@code now}. */
        public float approach(double now) {
            return (float) Math.max(0, Math.min(1, (now - reveal()) / duration));
        }

        /** Whether its impact has struck at game time {@code now}. */
        public boolean struck(double now) {
            return impact > 0 && now >= impact + STRIKE;
        }

        State impactAt(long t) {
            return new State(on, dimension, start, duration, yaw, t, 0, worlds, style, ending, elu);
        }

        State stopAt(long t) {
            return new State(on, dimension, start, duration, yaw, impact, t, worlds, style, ending, elu);
        }

        State endingAs(String words) {
            return new State(on, dimension, start, duration, yaw, impact, stop, worlds, style, words, elu);
        }

        State eluAs(String who) {
            return new State(on, dimension, start, duration, yaw, impact, stop, worlds, style, ending, who);
        }
    }

    /** Kept with the world. */
    public static final class Data extends SavedData {
        State state = NONE;
        /** The music an incursion plays (the hash of a file sent from the triggers' screen), or "" for none. */
        String music = "";
        /** The words written in the white at an incursion's end ("" for the default ones). */
        String ending = "";
        /** The incursion's chosen one (a player's id and name, "" for none). */
        String elu = "", eluName = "";

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            d.music = tag.getString("Music");
            d.ending = tag.getString("Ending");
            d.elu = tag.getString("Elu");
            d.eluName = tag.getString("EluName");
            if (tag.getBoolean("On")) {
                d.state = new State(true, tag.getString("Dimension"), tag.getLong("Start"), Math.max(1, tag.getInt("Duration")), tag.getFloat("Yaw"),
                        tag.getLong("Impact"), tag.getLong("Stop"), Math.max(1, Math.min(2, tag.getInt("Worlds"))), Math.max(0, Math.min(1, tag.getInt("Style"))),
                        d.ending, d.elu);
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putBoolean("On", state.on());
            tag.putString("Dimension", state.dimension());
            tag.putLong("Start", state.start());
            tag.putInt("Duration", state.duration());
            tag.putFloat("Yaw", state.yaw());
            tag.putLong("Impact", state.impact());
            tag.putLong("Stop", state.stop());
            tag.putInt("Worlds", state.worlds());
            tag.putInt("Style", state.style());
            tag.putString("Music", music);
            tag.putString("Ending", ending);
            tag.putString("Elu", elu);
            tag.putString("EluName", eluName);
            return tag;
        }
    }

    static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null),
                ArcanesOublies.MODID + "_incursion");
    }

    public static State state(MinecraftServer server) {
        return data(server).state;
    }

    private static void set(MinecraftServer server, State s) {
        Data d = data(server);
        d.state = s;
        d.setDirty();
        PacketDistributor.sendToAllPlayers(s);
    }

    /**
     * One beginning in {@code level}, at {@code yaw}, coming as near as it will in {@code ticks}, from game time
     * {@code start}: {@code worlds} other worlds (1 or 2), in {@code style}.
     */
    public static void start(ServerLevel level, int ticks, float yaw, long start, int worlds, int style) {
        set(level.getServer(), new State(true, level.dimension().location().toString(), start, Math.max(1, ticks), yaw, 0, 0,
                Math.max(1, Math.min(2, worlds)), Math.max(0, Math.min(1, style)), data(level.getServer()).ending, data(level.getServer()).elu));
        music(level.getServer(), watchers(level.getServer()));
    }

    /** The players in the incursion's dimension. */
    static java.util.List<ServerPlayer> watchers(MinecraftServer server) {
        String dim = state(server).dimension();
        return server.getPlayerList().getPlayers().stream().filter(p -> p.level().dimension().location().toString().equals(dim)).toList();
    }

    /** Its music, if one is chosen, for these players: looped, faded in. */
    static void music(MinecraftServer server, java.util.Collection<ServerPlayer> who) {
        String hash = data(server).music;
        if (!hash.isEmpty() && !com.waylays.arcanes.rp.triggers.TriggerMusic.playTo(who, hash, 1, true, 60, 100)) {
            ArcanesOublies.LOGGER.warn("The incursion's music {} is not on the server any more", hash);
        }
    }

    /** The impact: false if there is no incursion going (or its end was called already). */
    public static boolean impact(MinecraftServer server) {
        return state(server).impact() == 0 && impact(server, server.overworld().getGameTime());
    }

    /** The impact as if called at game time {@code at} (for the tests: its later moments without waiting for them). */
    public static boolean impact(MinecraftServer server, long at) {
        State s = state(server);
        if (!s.on() || s.stop() > 0) {
            return false;
        }
        set(server, s.impactAt(at));
        return true;
    }

    /** It fades away (before its impact), or the players wake up from its white (after it): false if there is none going or it was stopped. */
    public static boolean stop(MinecraftServer server) {
        return stop(server, server.overworld().getGameTime());
    }

    /** The stop as if called at game time {@code at} (for the tests: the waking up's later moments without waiting). */
    public static boolean stop(MinecraftServer server, long at) {
        State s = state(server);
        if (!s.on() || s.stop() > 0) {
            return false;
        }
        set(server, s.stopAt(at));
        if (s.impact() > 0) {
            com.waylays.arcanes.rp.incursion.elu.Elu.wake(server);
        }
        if (!data(server).music.isEmpty() && s.impact() == 0) {
            com.waylays.arcanes.rp.triggers.TriggerMusic.stopFor(watchers(server), FADE_OUT);
        }
        return true;
    }

    /** The words written in the white at the end ("" for the default ones), for this incursion and the next ones. */
    public static void ending(MinecraftServer server, String words) {
        String w = words.length() > ENDING_MAX ? words.substring(0, ENDING_MAX) : words;
        Data d = data(server);
        d.ending = w;
        d.setDirty();
        if (d.state.on()) {
            set(server, d.state.endingAs(w));
        }
    }

    /** The incursion's chosen one ({@code null}: none), for this incursion and the next ones. */
    public static void chooseElu(MinecraftServer server, ServerPlayer who) {
        Data d = data(server);
        d.elu = who == null ? "" : who.getUUID().toString();
        d.eluName = who == null ? "" : who.getGameProfile().getName();
        d.setDirty();
        if (d.state.on()) {
            set(server, d.state.eluAs(d.elu));
        }
    }

    /** The chosen one's name ("" for none). */
    public static String eluName(MinecraftServer server) {
        return data(server).eluName;
    }

    /** None any more, at once (for the tests). */
    public static void clear(MinecraftServer server) {
        if (slowed) {
            server.tickRateManager().setTickRate(20);
            slowed = false;
        }
        com.waylays.arcanes.rp.incursion.elu.Elu.wake(server);
        if (state(server).on() && !data(server).music.isEmpty()) {
            com.waylays.arcanes.rp.triggers.TriggerMusic.stopFor(watchers(server), 20);
        }
        set(server, NONE);
    }

    /** Whose music was cut at the silence before the impact (the impact's game time). */
    private static long musicCut = -1;

    /** Each tick: what it does to the world; the music cut dead when the silence falls; once stopped and faded, forgotten. */
    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        State s = state(server);
        // The chosen one's scene goes on even once the incursion is cleared (until it is ended)
        com.waylays.arcanes.rp.incursion.elu.Elu.tick(server, s, server.overworld().getGameTime());
        if (!s.on()) {
            return;
        }
        long now = server.overworld().getGameTime();
        ServerLevel level = null;
        for (ServerLevel l : server.getAllLevels()) {
            if (l.dimension().location().toString().equals(s.dimension())) {
                level = l;
            }
        }
        if (level != null) {
            IncursionWorld.tick(level, s, now);
        }
        slowMotion(server, s, now);
        if (s.impact() > 0 && now >= s.impact() + RUSH && musicCut != s.impact()) {
            musicCut = s.impact();
            if (!data(server).music.isEmpty()) {
                com.waylays.arcanes.rp.triggers.TriggerMusic.stopFor(watchers(server), 0);
            }
        }
        if (server.getTickCount() % 20 == 3 && s.over(now)) {
            set(server, NONE);
        }
    }

    /** Whether the world was slowed down by an incursion (so that only what it slowed is set back). */
    private static boolean slowed;

    /**
     * The slowed last seconds: the whole world (the game's own tick rate) slowing more and more, down to a tenth of its
     * pace, then back to its pace as the silence falls. Never left slowed.
     */
    private static void slowMotion(MinecraftServer server, State s, long now) {
        long t = now - s.impact();
        if (s.on() && s.impact() > 0 && s.stop() == 0 && t >= 0 && t < RUSH && !IncursionWorld.spared) {
            float p = t / (float) RUSH;
            server.tickRateManager().setTickRate(20 * (1 - .9f * p * p));
            slowed = true;
        } else if (slowed) {
            server.tickRateManager().setTickRate(20);
            slowed = false;
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            arrive(p);
        }
    }

    @SubscribeEvent
    public static void onTravel(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            arrive(p);
        }
    }

    /** A player arriving: where the incursion is at, and its music if it is going on where they are. */
    private static void arrive(ServerPlayer p) {
        State s = state(p.server);
        PacketDistributor.sendToPlayer(p, s);
        if (s.on() && s.stop() == 0 && s.impact() == 0 && p.level().dimension().location().toString().equals(s.dimension())) {
            music(p.server, java.util.List.of(p));
        }
    }

    // ---------------------------------------------------------------- the command

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("incursion").requires(s -> s.hasPermission(2))
                .then(Commands.literal("lancer")
                        .executes(c -> launch(c, 10, 1, RED))
                        .then(Commands.argument("minutes", IntegerArgumentType.integer(1, 120))
                                .executes(c -> launch(c, minutes(c), 1, RED))
                                .then(Commands.argument("mondes", IntegerArgumentType.integer(1, 2))
                                        .executes(c -> launch(c, minutes(c), worlds(c), RED))
                                        .then(Commands.literal("rouge").executes(c -> launch(c, minutes(c), worlds(c), RED)))
                                        .then(Commands.literal("vert").executes(c -> launch(c, minutes(c), worlds(c), GREEN))))))
                .then(Commands.literal("impact").executes(c -> {
                    if (!impact(c.getSource().getServer())) {
                        c.getSource().sendFailure(Component.translatable("rp.arcanes_oublies.incursion.none"));
                        return 0;
                    }
                    c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.incursion.impact").withStyle(ChatFormatting.GOLD), true);
                    return 1;
                }))
                .then(Commands.literal("musique")
                        .executes(c -> {
                            String hash = data(c.getSource().getServer()).music;
                            var track = com.waylays.arcanes.rp.triggers.TriggerMusic.tracks(c.getSource().getServer()).get(hash);
                            c.getSource().sendSuccess(() -> track == null ? Component.translatable("rp.arcanes_oublies.incursion.music_none")
                                    : Component.translatable("rp.arcanes_oublies.incursion.music_is", track.title()), false);
                            return 1;
                        })
                        .then(Commands.literal("aucune").executes(c -> {
                            Data kept = data(c.getSource().getServer());
                            kept.music = "";
                            kept.setDirty();
                            c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.incursion.music_none"), true);
                            return 1;
                        }))
                        .then(Commands.argument("piste", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                                .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                        com.waylays.arcanes.rp.triggers.TriggerMusic.tracks(c.getSource().getServer()).values().stream()
                                                .map(t -> t.title()), b))
                                .executes(Incursion::chooseMusic)))
                .then(com.waylays.arcanes.rp.incursion.elu.Elu.command())
                .then(Commands.literal("fin")
                        .executes(c -> {
                            String words = data(c.getSource().getServer()).ending;
                            c.getSource().sendSuccess(() -> words.isEmpty()
                                    ? Component.translatable("rp.arcanes_oublies.incursion.ending_is", Component.translatable("rp.arcanes_oublies.incursion.ending_default"))
                                    : Component.translatable("rp.arcanes_oublies.incursion.ending_is", words), false);
                            return 1;
                        })
                        .then(Commands.literal("aucune").executes(c -> {
                            ending(c.getSource().getServer(), "");
                            c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.incursion.ending_reset"), true);
                            return 1;
                        }))
                        .then(Commands.argument("texte", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(c -> {
                            String words = com.mojang.brigadier.arguments.StringArgumentType.getString(c, "texte").trim();
                            ending(c.getSource().getServer(), words);
                            c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.incursion.ending_set", words), true);
                            return 1;
                        })))
                .then(Commands.literal("stop").executes(c -> {
                    boolean ashes = state(c.getSource().getServer()).impact() > 0;
                    if (!stop(c.getSource().getServer())) {
                        c.getSource().sendFailure(Component.translatable("rp.arcanes_oublies.incursion.none"));
                        return 0;
                    }
                    c.getSource().sendSuccess(() -> Component.translatable(ashes ? "rp.arcanes_oublies.incursion.cleared"
                            : "rp.arcanes_oublies.incursion.stopped").withStyle(ChatFormatting.GRAY), true);
                    return 1;
                })));
    }

    /** {@code /incursion musique <piste>}: a file sent from the triggers' screen, by its title (or its hash). */
    private static int chooseMusic(CommandContext<CommandSourceStack> c) {
        String want = com.mojang.brigadier.arguments.StringArgumentType.getString(c, "piste").trim();
        var tracks = com.waylays.arcanes.rp.triggers.TriggerMusic.tracks(c.getSource().getServer());
        com.waylays.arcanes.rp.triggers.TriggerNet.Track found = tracks.get(want);
        if (found == null) {
            for (var t : tracks.values()) {
                if (t.title().equalsIgnoreCase(want)) {
                    found = t;
                    break;
                }
            }
        }
        if (found == null) {
            for (var t : tracks.values()) {
                if (t.title().toLowerCase(java.util.Locale.ROOT).contains(want.toLowerCase(java.util.Locale.ROOT))) {
                    found = t;
                    break;
                }
            }
        }
        if (found == null) {
            c.getSource().sendFailure(Component.translatable("rp.arcanes_oublies.incursion.music_unknown", want));
            return 0;
        }
        Data d = data(c.getSource().getServer());
        d.music = found.hash();
        d.setDirty();
        String title = found.title();
        c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.incursion.music_set", title), true);
        return 1;
    }

    private static int minutes(CommandContext<CommandSourceStack> c) {
        return IntegerArgumentType.getInteger(c, "minutes");
    }

    private static int worlds(CommandContext<CommandSourceStack> c) {
        return IntegerArgumentType.getInteger(c, "mondes");
    }

    private static int launch(CommandContext<CommandSourceStack> c, int minutes, int worlds, int style) {
        ServerLevel level = c.getSource().getLevel();
        start(level, minutes * 1200, c.getSource().getRotation().y, level.getGameTime(), worlds, style);
        c.getSource().sendSuccess(() -> Component.translatable(worlds > 1 ? "rp.arcanes_oublies.incursion.started_two" : "rp.arcanes_oublies.incursion.started",
                minutes).withStyle(ChatFormatting.RED), true);
        return 1;
    }

    public static void payloads(PayloadRegistrar r) {
        r.playToClient(State.TYPE, State.CODEC, (s, c) -> c.enqueueWork(() -> com.waylays.arcanes.rp.incursion.client.IncursionClient.state(s)));
        com.waylays.arcanes.rp.incursion.elu.Elu.payloads(r);
    }
}
