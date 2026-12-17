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
 * An incursion (game masters, {@code /incursion}): another world, an Earth that is not ours, appears in the sky and comes
 * down on this one. Small at first, it grows faster and faster until it fills half the sky; the sky turns red, the ground
 * shakes harder and the thunder rolls more often. Then the game master ends it: {@code /incursion impact} (it rushes in,
 * a blinding flash, a great boom, and it is gone) or {@code /incursion stop} (it fades away). Nothing in the world is
 * broken: it is all in the sky and before the players' eyes.
 * <ul>
 * <li>{@code /incursion lancer [minutes]}: it appears where the game master looks (its height in the sky fixed), and
 * takes that long (10 minutes if not given, 1 to 120) to come as near as it will.</li>
 * <li>{@code /incursion impact}, {@code /incursion stop}.</li>
 * </ul>
 * Seen by everyone in the dimension it was started in; kept with the world (it goes on after a restart), sent to every
 * player who arrives. Each player's screen works out where it is from the game's time, so all see it alike.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class Incursion {
    /** Ticks: the fade in, the fade out after a stop, the rush before the impact, the red sky clearing after it. */
    public static final int FADE_IN = 60, FADE_OUT = 100, RUSH = 40, AFTERMATH = 400;
    public static final State NONE = new State(false, "", 0, 1, 0, 0, 0);

    private Incursion() {}

    /**
     * Where an incursion is at: whether there is one, its dimension, when it started and how long it takes to come
     * (ticks of the game's time), where it is (the yaw it appeared at), and when its impact or its stop was called (0: not).
     */
    public record State(boolean on, String dimension, long start, int duration, float yaw, long impact, long stop) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(ArcanesOublies.id("incursion"));
        public static final StreamCodec<FriendlyByteBuf, State> CODEC = CustomPacketPayload.codec((s, b) -> {
            b.writeBoolean(s.on);
            b.writeUtf(s.dimension, 256);
            b.writeLong(s.start);
            b.writeVarInt(s.duration);
            b.writeFloat(s.yaw);
            b.writeLong(s.impact);
            b.writeLong(s.stop);
        }, b -> new State(b.readBoolean(), b.readUtf(256), b.readLong(), Math.max(1, b.readVarInt()), b.readFloat(), b.readLong(), b.readLong()));

        @Override
        public Type<State> type() {
            return TYPE;
        }

        /** Whether it is over at game time {@code now} (faded after a stop, or cleared after its impact). */
        public boolean over(long now) {
            return !on || stop > 0 && now > stop + FADE_OUT || impact > 0 && now > impact + RUSH + AFTERMATH;
        }
    }

    /** Kept with the world. */
    public static final class Data extends SavedData {
        State state = NONE;

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            if (tag.getBoolean("On")) {
                d.state = new State(true, tag.getString("Dimension"), tag.getLong("Start"), Math.max(1, tag.getInt("Duration")), tag.getFloat("Yaw"),
                        tag.getLong("Impact"), tag.getLong("Stop"));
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

    /** One beginning in {@code level}, at {@code yaw}, coming as near as it will in {@code ticks}, from game time {@code start}. */
    public static void start(ServerLevel level, int ticks, float yaw, long start) {
        set(level.getServer(), new State(true, level.dimension().location().toString(), start, Math.max(1, ticks), yaw, 0, 0));
    }

    /** The impact: false if there is no incursion going (or its end was called already). */
    public static boolean impact(MinecraftServer server) {
        State s = state(server);
        if (!s.on() || s.impact() > 0 || s.stop() > 0) {
            return false;
        }
        set(server, new State(true, s.dimension(), s.start(), s.duration(), s.yaw(), server.overworld().getGameTime(), 0));
        return true;
    }

    /** It fades away: false if there is no incursion going (or its end was called already). */
    public static boolean stop(MinecraftServer server) {
        State s = state(server);
        if (!s.on() || s.impact() > 0 || s.stop() > 0) {
            return false;
        }
        set(server, new State(true, s.dimension(), s.start(), s.duration(), s.yaw(), 0, server.overworld().getGameTime()));
        return true;
    }

    /** None any more, at once (for the tests). */
    public static void clear(MinecraftServer server) {
        set(server, NONE);
    }

    /** Once it has played out: forgotten, and the players told. */
    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 3) {
            return;
        }
        State s = state(server);
        if (s.on() && s.over(server.overworld().getGameTime())) {
            set(server, NONE);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            PacketDistributor.sendToPlayer(p, state(p.server));
        }
    }

    @SubscribeEvent
    public static void onTravel(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            PacketDistributor.sendToPlayer(p, state(p.server));
        }
    }

    // ---------------------------------------------------------------- the command

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("incursion").requires(s -> s.hasPermission(2))
                .then(Commands.literal("lancer")
                        .executes(c -> launch(c, 10))
                        .then(Commands.argument("minutes", IntegerArgumentType.integer(1, 120))
                                .executes(c -> launch(c, IntegerArgumentType.getInteger(c, "minutes")))))
                .then(Commands.literal("impact").executes(c -> {
                    if (!impact(c.getSource().getServer())) {
                        c.getSource().sendFailure(Component.translatable("rp.arcanes_oublies.incursion.none"));
                        return 0;
                    }
                    c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.incursion.impact").withStyle(ChatFormatting.GOLD), true);
                    return 1;
                }))
                .then(Commands.literal("stop").executes(c -> {
                    if (!stop(c.getSource().getServer())) {
                        c.getSource().sendFailure(Component.translatable("rp.arcanes_oublies.incursion.none"));
                        return 0;
                    }
                    c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.incursion.stopped").withStyle(ChatFormatting.GRAY), true);
                    return 1;
                })));
    }

    private static int launch(CommandContext<CommandSourceStack> c, int minutes) {
        ServerLevel level = c.getSource().getLevel();
        start(level, minutes * 1200, c.getSource().getRotation().y, level.getGameTime());
        c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.incursion.started", minutes).withStyle(ChatFormatting.RED), true);
        return 1;
    }

    public static void payloads(PayloadRegistrar r) {
        r.playToClient(State.TYPE, State.CODEC, (s, c) -> c.enqueueWork(() -> com.waylays.arcanes.rp.incursion.client.IncursionClient.state(s)));
    }
}
