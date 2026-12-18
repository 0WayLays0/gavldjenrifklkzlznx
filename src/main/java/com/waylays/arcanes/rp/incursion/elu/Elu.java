package com.waylays.arcanes.rp.incursion.elu;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.registry.ModItems;
import com.waylays.arcanes.rp.incursion.Incursion;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

/**
 * An incursion's chosen one (game masters, {@code /incursion elu <player>}): while everyone else is held in the white of
 * the impact, the chosen one lives another end, told like a film (INSPIRED by the series Loki), about twenty-five
 * minutes long. Before the impact their screen turns green, threads creeping over it; at the strike they are taken out
 * of time, to the End of Time ({@link EluWorld}), where the Horloger, a flickering guide with a clock for a face, leads
 * them through the Bureau des Temps ({@link EluRooms}):
 * <ol>
 * <li>ARRIVAL, WAITING: the waiting hall; a ticket, the board calling its number (and the aisle where their file is),
 * time starting to come undone, the gate opening;</li>
 * <li>CORRIDOR: the corridor of clocks loops on itself until they touch the one clock running forwards;</li>
 * <li>ARCHIVES: their file at the end of their aisle, stamped at the bell;</li>
 * <li>TRIBUNAL: in the defendant's ring, sentenced to be pruned; the tribunal tears open, they flee by a time door;</li>
 * <li>HUB, FRAGMENT: the hall of time doors: in each of three fragments of other worlds (theirs frozen at the impact,
 * one burnt to ashes, one drowned) a golden thread to bring back;</li>
 * <li>ELEVATOR, THEATER, CONTROL: the glass lift up the tower over the city, a film of the end of worlds (showing the
 * levers' order), the control room's four levers opening the great door;</li>
 * <li>DOOR: the Horloger's farewell, the great door opening on the void and the loom;</li>
 * <li>GANTRY then ATTEMPT: they must reach the loom before it tears, then take hold of it: aim at its heart and hold the
 * use button while its threads throw their aim off. The first attempt always fails, the second one time in two, the
 * third (and any after) holds; FAIL: it explodes, time winds back;</li>
 * <li>SUCCESS, THRONE: the loom torn apart, lifted to its middle where a throne rises, the branches gathered behind them,
 * crowned with horns; there they stay until the game master's stop, then wake up with the others, the crown kept.</li>
 * </ol>
 * The camera stays theirs all through (their look only guided, gently, at the big moments). Each puzzle has hints, and
 * is done for them after a few minutes, so the film always reaches its end. Never hurt there; in adventure mode for the
 * scene (the game mode given back after). Kept with the world: who is in it, where they came from (where they go back to).
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class Elu {
    public static final int NONE = 0, ARRIVAL = 1, WAITING = 2, CORRIDOR = 3, ARCHIVES = 4, TRIBUNAL = 5, HUB = 6, FRAGMENT = 7, ELEVATOR = 8,
            THEATER = 9, CONTROL = 10, DOOR = 11, GANTRY = 12, ATTEMPT = 13, FAIL = 14, SUCCESS = 15, THRONE = 16;
    /** What is done (the scene's flags): the ticket, its number called, the corridor's clock, the file, its stamp... */
    public static final int F_TICKET = 1, F_CALLED = 1 << 1, F_GATE = 1 << 2, F_CLOCK = 1 << 3, F_FILE = 1 << 4, F_STAMP = 1 << 5,
            F_ESCAPE = 1 << 6, F_THREAD = 1 << 7, F_TOP = 1 << 10, F_FILM = 1 << 11, F_LEVERS = 1 << 12, F_HINT = 1 << 13, F_LOOPED = 1 << 14;
    /** Ticks: the arrival's film, an attempt's time (from the gantry's start), a failure, the success; the film's length. */
    public static final int ARRIVAL_TIME = 200, ATTEMPT_TIME = 1800, FAIL_TIME = 170, REWIND_AT = 100, SUCCESS_TIME = 300, FILM_TIME = 900;
    /** The waiting hall: the board counting up to one's number, calling it, the gate opening (ticks from the ticket). */
    public static final int BOARD_TIME = 300, GATE_AT = 600;
    /** The tribunal (ticks from the sentence's start): the tear, the time door opening. */
    public static final int TEAR_AT = 250, TEAR_TIME = 110, ESCAPE_AT = 330;
    /** The farewell (ticks): the great door opening from then, the gantry. */
    public static final int DOOR_OPENS = 470, FAREWELL_TIME = 560;
    /** How long before a hint, before the Horloger does it himself. */
    static final int HINT_AFTER = 2400, AUTO_AFTER = 4800;
    /** How far a hold must go to hold the loom, how far each attempt can get before it gives way. */
    private static final float GRIP_RATE = .0065f, GRIP_LOSS = .004f;
    /** How close (degrees) the aim must stay to the heart. */
    public static final float AIM = 13;
    static final Set<RelativeMovement> KEEP_LOOK = EnumSet.of(RelativeMovement.X_ROT, RelativeMovement.Y_ROT);

    private Elu() {}

    // ---------------------------------------------------------------- where it is at

    /** The scene now (sent to the chosen one's screen). */
    public record Scene(int phase, int step, long since, long phaseSince, int attempt, float grip, long deadline, int flags, int ticket, int aisle,
                        int clock, int order, int pressed, int fragment) implements CustomPacketPayload {
        public static final Type<Scene> TYPE = new Type<>(ArcanesOublies.id("elu_scene"));
        public static final StreamCodec<FriendlyByteBuf, Scene> CODEC = CustomPacketPayload.codec((s, b) -> {
            b.writeVarInt(s.phase);
            b.writeVarInt(s.step);
            b.writeLong(s.since);
            b.writeLong(s.phaseSince);
            b.writeVarInt(s.attempt);
            b.writeFloat(s.grip);
            b.writeLong(s.deadline);
            b.writeVarInt(s.flags);
            b.writeVarInt(s.ticket);
            b.writeVarInt(s.aisle);
            b.writeVarInt(s.clock);
            b.writeVarInt(s.order);
            b.writeVarInt(s.pressed);
            b.writeVarInt(s.fragment + 1);
        }, b -> new Scene(b.readVarInt(), b.readVarInt(), b.readLong(), b.readLong(), b.readVarInt(), b.readFloat(), b.readLong(), b.readVarInt(),
                b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt() - 1));
        public static final Scene IDLE = new Scene(NONE, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1);

        public boolean has(int flag) {
            return (flags & flag) != 0;
        }

        /** Whether the golden thread of fragment {@code k} is brought back. */
        public boolean thread(int k) {
            return has(F_THREAD << k);
        }

        public int threads() {
            return (thread(0) ? 1 : 0) + (thread(1) ? 1 : 0) + (thread(2) ? 1 : 0);
        }

        /** The lever to throw {@code k}-th (0 red, 1 green, 2 blue, 3 yellow). */
        public int lever(int k) {
            return Elu.lever(order, k);
        }

        @Override
        public Type<Scene> type() {
            return TYPE;
        }
    }

    /** One line of the film's narration for the chosen one (a key of the lang files, an argument). */
    public record Line(String key, String arg) implements CustomPacketPayload {
        public static final Type<Line> TYPE = new Type<>(ArcanesOublies.id("elu_line"));
        public static final StreamCodec<FriendlyByteBuf, Line> CODEC = CustomPacketPayload.codec((l, b) -> {
            b.writeUtf(l.key, 128);
            b.writeUtf(l.arg, 128);
        }, b -> new Line(b.readUtf(128), b.readUtf(128)));

        @Override
        public Type<Line> type() {
            return TYPE;
        }
    }

    /** From the chosen one's screen, each tick of an attempt: whether they hold on, aiming at the heart. */
    public record Grip(boolean holding) implements CustomPacketPayload {
        public static final Type<Grip> TYPE = new Type<>(ArcanesOublies.id("elu_grip"));
        public static final StreamCodec<FriendlyByteBuf, Grip> CODEC = CustomPacketPayload.codec((g, b) -> b.writeBoolean(g.holding),
                b -> new Grip(b.readBoolean()));

        @Override
        public Type<Grip> type() {
            return TYPE;
        }
    }

    /** The {@code k}-th lever of an order (four levers, two bits each). */
    public static int lever(int order, int k) {
        return order >> (2 * k) & 3;
    }

    /** Kept with the world. */
    public static final class Data extends SavedData {
        UUID who;
        int phase = NONE, step;
        long since, phaseSince, deadline, forImpact;
        int attempt;
        float grip;
        boolean lucky, holding, crowned;
        long heldAt;
        /** The puzzles: what is done, the ticket and its aisle, the clock running forwards, the levers' order, ... */
        int flags, ticket, aisle, clock, order, pressed, fragment = -1, loops, wrongs;
        /** A line said not long ago (not said again too soon). */
        long saidAt;
        /** The builds laid once: as they were laid, the figures with them. */
        int cityVersion;
        boolean figures;
        /** Where they came from, how they played. */
        String backDim = "";
        double backX, backY, backZ;
        float backYaw, backPitch;
        int backMode;
        /** Lines already told (so each is told once). */
        final Set<String> told = new java.util.HashSet<>();

        boolean has(int flag) {
            return (flags & flag) != 0;
        }

        static Data load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
            Data d = new Data();
            if (tag.hasUUID("Who")) {
                d.who = tag.getUUID("Who");
            }
            d.phase = tag.getInt("Phase");
            d.step = tag.getInt("Step");
            d.since = tag.getLong("Since");
            d.phaseSince = tag.getLong("PhaseSince");
            d.deadline = tag.getLong("Deadline");
            d.forImpact = tag.getLong("ForImpact");
            d.attempt = tag.getInt("Attempt");
            d.lucky = tag.getBoolean("Lucky");
            d.crowned = tag.getBoolean("Crowned");
            d.flags = tag.getInt("Flags");
            d.ticket = tag.getInt("Ticket");
            d.aisle = tag.getInt("Aisle");
            d.clock = tag.getInt("Clock");
            d.order = tag.getInt("Order");
            d.pressed = tag.getInt("Pressed");
            d.fragment = tag.contains("Fragment") ? tag.getInt("Fragment") : -1;
            d.loops = tag.getInt("Loops");
            d.wrongs = tag.getInt("Wrongs");
            d.cityVersion = tag.getInt("CityVersion");
            d.figures = tag.getBoolean("Figures");
            d.backDim = tag.getString("BackDim");
            d.backX = tag.getDouble("BackX");
            d.backY = tag.getDouble("BackY");
            d.backZ = tag.getDouble("BackZ");
            d.backYaw = tag.getFloat("BackYaw");
            d.backPitch = tag.getFloat("BackPitch");
            d.backMode = tag.getInt("BackMode");
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
            if (who != null) {
                tag.putUUID("Who", who);
            }
            tag.putInt("Phase", phase);
            tag.putInt("Step", step);
            tag.putLong("Since", since);
            tag.putLong("PhaseSince", phaseSince);
            tag.putLong("Deadline", deadline);
            tag.putLong("ForImpact", forImpact);
            tag.putInt("Attempt", attempt);
            tag.putBoolean("Lucky", lucky);
            tag.putBoolean("Crowned", crowned);
            tag.putInt("Flags", flags);
            tag.putInt("Ticket", ticket);
            tag.putInt("Aisle", aisle);
            tag.putInt("Clock", clock);
            tag.putInt("Order", order);
            tag.putInt("Pressed", pressed);
            tag.putInt("Fragment", fragment);
            tag.putInt("Loops", loops);
            tag.putInt("Wrongs", wrongs);
            tag.putInt("CityVersion", cityVersion);
            tag.putBoolean("Figures", figures);
            tag.putString("BackDim", backDim);
            tag.putDouble("BackX", backX);
            tag.putDouble("BackY", backY);
            tag.putDouble("BackZ", backZ);
            tag.putFloat("BackYaw", backYaw);
            tag.putFloat("BackPitch", backPitch);
            tag.putInt("BackMode", backMode);
            return tag;
        }
    }

    static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null),
                ArcanesOublies.MODID + "_elu");
    }

    /** The scene's phase now (for the tests). */
    public static int phase(MinecraftServer server) {
        return data(server).phase;
    }

    /** The attempt now (1 the first), for the tests. */
    public static int attempt(MinecraftServer server) {
        return data(server).attempt;
    }

    /** The scene's flags now (for the tests). */
    public static int flags(MinecraftServer server) {
        return data(server).flags;
    }

    private static Scene scene(Data d) {
        return new Scene(d.phase, d.step, d.since, d.phaseSince, d.attempt, d.grip, d.deadline, d.flags, d.ticket, d.aisle, d.clock, d.order,
                d.pressed, d.fragment);
    }

    static void send(MinecraftServer server, Data d) {
        d.setDirty();
        ServerPlayer p = d.who == null ? null : server.getPlayerList().getPlayer(d.who);
        if (p != null) {
            PacketDistributor.sendToPlayer(p, scene(d));
        }
    }

    static void line(ServerPlayer p, Data d, String key) {
        line(p, d, key, "", key);
    }

    static void line(ServerPlayer p, Data d, String key, String arg) {
        line(p, d, key, arg, key);
    }

    /** A line of the narration, told once (once for each {@code once}). */
    static void line(ServerPlayer p, Data d, String key, String arg, String once) {
        boolean eachAttempt = key.startsWith("gantry") || key.startsWith("platform") || key.startsWith("fail");
        if (d.told.add(eachAttempt ? once + "#" + d.attempt : once)) {
            say(p, key, arg);
        }
    }

    /** A line of the narration, however often. */
    static void say(ServerPlayer p, String key, String arg) {
        PacketDistributor.sendToPlayer(p, new Line("rp.arcanes_oublies.elu." + key, arg));
    }

    /** A line said again only after a while (bumping into a shut door, and such). */
    static void sayNow(ServerPlayer p, Data d, long now, String key, String arg) {
        if (now - d.saidAt > 80) {
            d.saidAt = now;
            say(p, key, arg);
        }
    }

    static void enter(MinecraftServer server, Data d, int phase, long now) {
        d.phase = phase;
        d.step = 0;
        d.since = now;
        d.phaseSince = now;
        send(server, d);
    }

    static void step(MinecraftServer server, Data d, int step, long now) {
        d.step = step;
        d.since = now;
        send(server, d);
    }

    /** Taken somewhere (out of a vehicle, still, unhurt by the fall), facing {@code yaw}. */
    static void go(ServerPlayer p, ServerLevel level, Vec3 at, float yaw, float pitch) {
        if (p.isPassenger()) {
            p.stopRiding();
        }
        p.teleportTo(level, at.x, at.y, at.z, yaw, pitch);
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
    }

    /** Moved without turning their head (in the same world). */
    static void shift(ServerPlayer p, Vec3 at) {
        p.connection.teleport(at.x, at.y, at.z, 0, 0, KEEP_LOOK);
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
    }

    // ---------------------------------------------------------------- the scene

    /** Whether the builds laid once are being laid now. */
    private static boolean laying;

    /** Each tick (from the incursion's): the builds laid, the scene begun at the strike, then run. */
    public static void tick(MinecraftServer server, Incursion.State s, long now) {
        Data d = data(server);
        EluWorld.tickDebris();
        ServerLevel level = EluWorld.level(server);
        if (level == null) {
            return;
        }
        if (laying && EluWorld.tickLaying()) {
            laying = false;
            d.cityVersion = EluWorld.CITY_VERSION;
            d.figures = true;
            d.setDirty();
        }
        if (d.phase == NONE) {
            // A chosen one named: what is laid once laid ahead of the strike
            if (!laying && !s.elu().isEmpty() && now % 100 == 0 && !EluWorld.cityLaid(level, d.cityVersion)) {
                layCity(level, d);
            }
            if (s.on() && s.impact() > 0 && s.stop() == 0 && s.struck(now) && !s.elu().isEmpty() && d.forImpact != s.impact()
                    && now - s.impact() - Incursion.STRIKE < 200) {
                begin(server, s, d, now);
            }
            return;
        }
        ServerPlayer p = d.who == null ? null : server.getPlayerList().getPlayer(d.who);
        if (p == null) {
            return;
        }
        if (p.level() != level) {
            // Somehow out of it: back in, where the scene is
            Vec3 at = safeSpot(d);
            go(p, level, at, 0, 0);
            return;
        }
        long t = now - d.since;
        RandomSource r = level.random;
        // Into the void: caught, put back where they should be
        if (p.getY() < 30 && d.phase != SUCCESS && d.phase != THRONE) {
            go(p, level, safeSpot(d), p.getYRot(), p.getXRot());
            say(p, "not_that_way", "");
        }
        switch (d.phase) {
            case GANTRY, ATTEMPT -> attempt(server, p, d, now, t);
            case FAIL -> {
                if (t == 22) {
                    EluWorld.blast(level, r);
                }
                if (t == REWIND_AT + 50) {
                    EluWorld.mendGantry(level);
                }
                if (t >= FAIL_TIME) {
                    d.attempt++;
                    startAttempt(server, p, d, now, true);
                }
            }
            case SUCCESS -> success(server, level, p, d, now, t, r);
            case THRONE -> {
                if (p.getVehicle() == null) {
                    seat(level, p);
                }
                if (t == 60) {
                    line(p, d, "throne.1");
                } else if (t == 220) {
                    line(p, d, "throne.2");
                } else if (t == 520) {
                    line(p, d, "h.throne");
                }
            }
            default -> EluRooms.tick(server, level, p, d, now, t, r);
        }
    }

    private static void layCity(ServerLevel level, Data d) {
        EluWorld.layCity(level, !d.figures);
        laying = true;
    }

    /** The farewell over: the first attempt (from where they are, behind the great door). */
    static void startAttempt(MinecraftServer server, ServerPlayer p, Data d, long now, boolean rewound) {
        ServerLevel level = EluWorld.level(server);
        if (rewound && level != null) {
            go(p, level, EluWorld.GANTRY_START, 0, 0);
        }
        d.grip = 0;
        d.deadline = now + ATTEMPT_TIME;
        enter(server, d, GANTRY, now);
        line(p, d, "gantry." + Math.min(4, d.attempt));
        if (rewound) {
            line(p, d, d.attempt == 2 ? "fail.after.1" : "fail2.after.1");
        }
    }

    /** An attempt: reaching the loom in time, then holding it (the first never holds, the second one time in two). */
    private static void attempt(MinecraftServer server, ServerPlayer p, Data d, long now, long t) {
        double dist = p.position().distanceTo(EluWorld.HEART);
        // Torn by it as one nears it: slower and slower
        if (t % 10 == 0) {
            int slow = dist < 30 ? 2 : dist < 60 ? 1 : dist < 90 ? 0 : -1;
            if (slow >= 0) {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, slow, false, false, false));
            }
        }
        if (d.phase == GANTRY && p.getZ() > EluWorld.PLATFORM_FROM) {
            line(p, d, "platform.1");
            d.phase = ATTEMPT;
            send(server, d);
        }
        if (d.phase == ATTEMPT) {
            boolean holding = d.holding && now - d.heldAt <= 3;
            float cap = d.attempt <= 1 ? .86f : d.attempt == 2 && !d.lucky ? .93f : 1.01f;
            d.grip = Mth.clamp(d.grip + (holding ? GRIP_RATE * (d.attempt >= 3 ? 1.25f : 1) : -GRIP_LOSS), 0, cap);
            if (now % 4 == 0) {
                send(server, d);
            }
            if (d.grip >= 1) {
                d.crowned = true;
                enter(server, d, SUCCESS, now);
                line(p, d, "success.1");
                return;
            }
            if (d.grip >= cap - .002f) {
                // It gives way, whatever one does
                fail(server, p, d, now);
                return;
            }
        }
        if (now >= d.deadline) {
            fail(server, p, d, now);
        }
    }

    private static void fail(MinecraftServer server, ServerPlayer p, Data d, long now) {
        enter(server, d, FAIL, now);
        line(p, d, "fail.1");
    }

    /** The success: held still, the loom torn apart round them, lifted to its middle, the throne rising under them. */
    private static void success(MinecraftServer server, ServerLevel level, ServerPlayer p, Data d, long now, long t, RandomSource r) {
        Vec3 from = EluWorld.PLATFORM.add(0, .2, 6);
        Vec3 to = EluWorld.SEAT.add(0, .6, 0);
        float k = Mth.clamp((t - 150) / 120f, 0, 1);
        k = k * k * (3 - 2 * k);
        Vec3 at = from.lerp(to, k).add(0, Math.sin(k * Math.PI) * 4, 0);
        p.setNoGravity(true);
        shift(p, at);
        if (t == 50) {
            line(p, d, "success.2");
        }
        if (t >= 70 && t < 150 && t % 4 == 0) {
            double done = (t - 70) / 80.0;
            EluWorld.tearLoom(level, done * 70 - 3.5, done * 70 + .5, r);
        }
        if (t == 150) {
            line(p, d, "success.3");
        }
        if (t >= 220 && t <= 260 && t % 2 == 0) {
            EluWorld.raiseThrone(level, (int) ((t - 220) / 2));
        }
        if (t >= SUCCESS_TIME) {
            p.setNoGravity(false);
            EluWorld.raiseThrone(level, 20);
            seat(level, p);
            crown(p);
            enter(server, d, THRONE, now);
        }
    }

    /** Seated on the throne (its seat made once, found again after). */
    private static void seat(ServerLevel level, ServerPlayer p) {
        Vec3 at = EluWorld.SEAT;
        EluSeat seat = level.getEntities(ModEntities.ELU_SEAT.get(), new net.minecraft.world.phys.AABB(at, at).inflate(3), e -> true)
                .stream().findFirst().orElse(null);
        if (seat == null) {
            seat = ModEntities.ELU_SEAT.get().create(level);
            if (seat == null) {
                return;
            }
            seat.moveTo(at.x, at.y, at.z, 180, 0);
            level.addFreshEntity(seat);
        }
        p.startRiding(seat, true);
    }

    private static void unseat(ServerLevel level) {
        Vec3 at = EluWorld.SEAT;
        for (EluSeat seat : level.getEntities(ModEntities.ELU_SEAT.get(), new net.minecraft.world.phys.AABB(at, at).inflate(8), e -> true)) {
            seat.ejectPassengers();
            seat.discard();
        }
    }

    /** The horned crown on their head (what was there put in their bag, or dropped if it is full). */
    private static void crown(ServerPlayer p) {
        ItemStack head = p.getItemBySlot(EquipmentSlot.HEAD);
        if (head.is(ModItems.HORNED_CROWN.get())) {
            return;
        }
        if (!head.isEmpty() && !p.getInventory().add(head.copy())) {
            p.drop(head.copy(), false);
        }
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.HORNED_CROWN.get()));
    }

    /** Where they should be if they fall, for the phase they are in. */
    static Vec3 safeSpot(Data d) {
        return switch (d.phase) {
            case ARRIVAL, WAITING -> EluWorld.ARRIVAL;
            case CORRIDOR -> new Vec3(.5, 64, -200.5);
            case ARCHIVES -> new Vec3(.5, 64, -122.5);
            case TRIBUNAL -> new Vec3(.5, 64, -82.5);
            case HUB -> EluWorld.HUB_ARRIVAL;
            case FRAGMENT -> EluWorld.FRAGMENT_ARRIVALS[Mth.clamp(d.fragment, 0, 2)];
            case ELEVATOR -> EluWorld.TOWER_BASE;
            case THEATER, CONTROL -> new Vec3(EluWorld.SHAFT_X, EluWorld.TOWER_TOP + 1, 63.5);
            case DOOR -> EluWorld.BEFORE_DOOR;
            case GANTRY, ATTEMPT, FAIL -> EluWorld.GANTRY_START;
            default -> EluWorld.SEAT;
        };
    }

    /** The puzzles set for this time: the clock running forwards, the levers' order. */
    private static void deal(Data d, RandomSource r) {
        d.flags = 0;
        d.step = 0;
        d.ticket = 0;
        d.aisle = 0;
        d.clock = r.nextInt(EluWorld.CLOCKS.length);
        int[] levers = {0, 1, 2, 3};
        for (int i = 3; i > 0; i--) {
            int j = r.nextInt(i + 1);
            int x = levers[i];
            levers[i] = levers[j];
            levers[j] = x;
        }
        d.order = levers[0] | levers[1] << 2 | levers[2] << 4 | levers[3] << 6;
        d.pressed = 0;
        d.fragment = -1;
        d.loops = 0;
        d.wrongs = 0;
        d.attempt = 1;
        d.lucky = r.nextBoolean();
        d.crowned = false;
        d.told.clear();
    }

    /** The scene begins: the chosen one taken out of time. */
    private static void begin(MinecraftServer server, Incursion.State s, Data d, long now) {
        d.forImpact = s.impact();
        UUID who;
        try {
            who = UUID.fromString(s.elu());
        } catch (IllegalArgumentException e) {
            return;
        }
        ServerPlayer p = server.getPlayerList().getPlayer(who);
        ServerLevel level = EluWorld.level(server);
        if (p == null || level == null) {
            return;
        }
        EluWorld.build(level);
        if (!laying && !EluWorld.cityLaid(level, d.cityVersion)) {
            layCity(level, d);
        }
        d.who = who;
        remember(p, d);
        deal(d, level.random);
        go(p, level, EluWorld.ARRIVAL, 0, 0);
        if (!p.isSpectator()) {
            p.setGameMode(GameType.ADVENTURE);
        }
        p.removeAllEffects();
        p.clearFire();
        p.setHealth(p.getMaxHealth());
        enter(server, d, ARRIVAL, now);
    }

    private static void remember(ServerPlayer p, Data d) {
        d.backDim = p.level().dimension().location().toString();
        d.backX = p.getX();
        d.backY = p.getY();
        d.backZ = p.getZ();
        d.backYaw = p.getYRot();
        d.backPitch = p.getXRot();
        d.backMode = p.gameMode.getGameModeForPlayer().getId();
    }

    /** The scene ends (the game master's stop, or the incursion cleared): the chosen one back where they were. */
    public static void wake(MinecraftServer server) {
        Data d = data(server);
        if (d.phase == NONE) {
            return;
        }
        ServerPlayer p = d.who == null ? null : server.getPlayerList().getPlayer(d.who);
        if (p != null) {
            bringBack(server, p, d);
        }
        d.phase = NONE;
        d.who = p == null ? d.who : null;
        d.setDirty();
        if (p != null) {
            PacketDistributor.sendToPlayer(p, Scene.IDLE);
        }
    }

    private static void bringBack(MinecraftServer server, ServerPlayer p, Data d) {
        ServerLevel there = EluWorld.level(server);
        if (there != null) {
            unseat(there);
        }
        if (p.isPassenger()) {
            p.stopRiding();
        }
        p.setNoGravity(false);
        EluRooms.dry(p);
        p.removeEffect(MobEffects.LEVITATION);
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(d.backDim.isEmpty() ? "minecraft:overworld" : d.backDim));
        ServerLevel back = server.getLevel(key);
        if (back == null) {
            back = server.overworld();
        }
        p.teleportTo(back, d.backX, d.backY, d.backZ, d.backYaw, d.backPitch);
        p.setGameMode(GameType.byId(d.backMode));
        p.resetFallDistance();
        if (d.crowned) {
            crown(p);
        }
    }

    /** A player arriving: one still owed their way back (the scene ended while they were away) is brought back. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) {
            return;
        }
        Data d = data(p.server);
        if (p.getUUID().equals(d.who)) {
            if (d.phase == NONE) {
                bringBack(p.server, p, d);
                d.who = null;
                d.setDirty();
            } else {
                PacketDistributor.sendToPlayer(p, scene(d));
            }
        }
    }

    /** Never hurt at the End of Time. */
    @SubscribeEvent
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && p.level().dimension() == EluWorld.DIMENSION) {
            event.setCanceled(true);
        }
    }

    /** Seated on the throne for good (until the game master's stop). */
    @SubscribeEvent
    public static void onMount(EntityMountEvent event) {
        if (event.isDismounting() && event.getEntityBeingMounted() instanceof EluSeat && event.getEntityMounting() instanceof ServerPlayer p
                && phase(p.server) == THRONE) {
            event.setCanceled(true);
        }
    }

    /**
     * Using a block at the End of Time: the bureau's things answer the chosen one (the ticket machine, the clocks, the
     * lecterns, the bell, the levers); nothing opens its own screen or works on its own there (but for those building it).
     */
    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().dimension() != EluWorld.DIMENSION || event.getEntity().isCreative()) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getEntity() instanceof ServerPlayer p) {
            Data d = data(p.server);
            if (p.getUUID().equals(d.who) && d.phase != NONE) {
                EluRooms.click(p.server, p.serverLevel(), p, d, event.getPos(), p.server.overworld().getGameTime());
            }
        }
    }

    /** No pearls or chorus fruit through the bureau's walls. */
    @SubscribeEvent
    public static void onPearl(EntityTeleportEvent.EnderPearl event) {
        if (event.getPlayer().level().dimension() == EluWorld.DIMENSION) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onChorus(EntityTeleportEvent.ChorusFruit event) {
        if (event.getEntityLiving().level().dimension() == EluWorld.DIMENSION) {
            event.setCanceled(true);
        }
    }

    /** From the chosen one's screen: holding on or not. */
    static void grip(ServerPlayer p, boolean holding) {
        Data d = data(p.server);
        if (p.getUUID().equals(d.who) && d.phase == ATTEMPT) {
            d.holding = holding;
            if (holding) {
                d.heldAt = p.server.overworld().getGameTime();
            }
        }
    }

    public static void payloads(PayloadRegistrar r) {
        r.playToClient(Scene.TYPE, Scene.CODEC, (s, c) -> c.enqueueWork(() -> com.waylays.arcanes.rp.incursion.elu.client.EluClient.scene(s)));
        r.playToClient(Line.TYPE, Line.CODEC, (l, c) -> c.enqueueWork(() -> com.waylays.arcanes.rp.incursion.elu.client.EluClient.line(l)));
        r.playToServer(Grip.TYPE, Grip.CODEC, (g, c) -> c.enqueueWork(() -> {
            if (c.player() instanceof ServerPlayer p) {
                grip(p, g.holding());
            }
        }));
    }

    // ---------------------------------------------------------------- the command

    /** {@code /incursion elu [joueur|aucun|ramener]}. */
    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("elu")
                .executes(c -> {
                    String who = Incursion.eluName(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> who.isEmpty() ? Component.translatable("rp.arcanes_oublies.elu.none")
                            : Component.translatable("rp.arcanes_oublies.elu.is", who), false);
                    return 1;
                })
                .then(Commands.literal("aucun").executes(c -> {
                    Incursion.chooseElu(c.getSource().getServer(), null);
                    c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.elu.none"), true);
                    return 1;
                }))
                .then(Commands.literal("ramener").executes(c -> {
                    if (phase(c.getSource().getServer()) == NONE) {
                        c.getSource().sendFailure(Component.translatable("rp.arcanes_oublies.elu.nobody_there"));
                        return 0;
                    }
                    wake(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.elu.brought_back"), true);
                    return 1;
                }))
                .then(Commands.argument("joueur", EntityArgument.player()).executes(c -> {
                    ServerPlayer p = EntityArgument.getPlayer(c, "joueur");
                    Incursion.chooseElu(c.getSource().getServer(), p);
                    c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.elu.set", p.getGameProfile().getName())
                            .withStyle(ChatFormatting.GREEN), true);
                    return 1;
                }));
    }

    // ---------------------------------------------------------------- for the tests

    /**
     * For the tests: the scene put straight at {@code phase} and its {@code step} ({@code attempt}: the attempt at the
     * loom, or the fragment one is in), {@code ago} ticks into it, the world as it would be by then.
     */
    public static void testAt(ServerPlayer p, int phase, int attempt, int step, long ago) {
        MinecraftServer server = p.server;
        Data d = data(server);
        ServerLevel level = EluWorld.level(server);
        if (level == null) {
            return;
        }
        long now = server.overworld().getGameTime();
        if (d.phase == NONE) {
            EluWorld.build(level);
            remember(p, d);
            deal(d, level.random);
            d.clock = 3;
            d.order = 2 | 0 << 2 | 3 << 4 | 1 << 6;
        }
        if (!EluWorld.cityLaid(level, d.cityVersion)) {
            // Laid all at once here (a test cannot wait for it)
            EluWorld.layCity(level, !d.figures);
            while (!EluWorld.tickLaying()) {
                // the next piece
            }
            laying = false;
            d.cityVersion = EluWorld.CITY_VERSION;
            d.figures = true;
        }
        d.who = p.getUUID();
        d.attempt = Math.max(1, attempt);
        d.grip = phase == ATTEMPT ? .55f : 0;
        d.deadline = now + ATTEMPT_TIME - ago;
        d.fragment = phase == FRAGMENT ? Mth.clamp(attempt, 0, 2) : -1;
        // What is done by then, the world as it is by then
        d.flags = 0;
        if (phase > WAITING || phase == WAITING && step >= 1) {
            d.ticket = 47;
            d.aisle = 5;
            d.flags |= F_TICKET;
        }
        if (phase > WAITING) {
            d.flags |= F_CALLED | F_GATE;
            EluWorld.openWaitingGate(level, level.random);
        }
        if (phase > CORRIDOR) {
            d.flags |= F_CLOCK | F_LOOPED;
        }
        if (phase > ARCHIVES) {
            d.flags |= F_FILE | F_STAMP;
            EluWorld.openArchivesGate(level, level.random);
        }
        if (phase > TRIBUNAL || phase == TRIBUNAL && step >= 2) {
            d.flags |= F_ESCAPE;
            EluWorld.tearCeiling(level, 0, 2, level.random);
        }
        if (phase == HUB) {
            d.flags |= step >= 1 ? F_THREAD : 0;
        }
        if (phase > FRAGMENT) {
            d.flags |= F_THREAD | F_THREAD << 1 | F_THREAD << 2;
        }
        if (phase > ELEVATOR) {
            d.flags |= F_TOP;
            EluWorld.liftFloor(level, true);
        }
        if (phase > THEATER) {
            d.flags |= F_FILM;
            EluWorld.openControlGate(level, level.random);
        }
        d.pressed = 0;
        if (phase > CONTROL || phase == CONTROL && step >= 1) {
            d.flags |= F_LEVERS;
            d.pressed = 4;
            for (int i = 0; i < 4; i++) {
                EluWorld.lever(level, i, true);
            }
        }
        if (phase == CONTROL && step == 0 && ago > 0) {
            d.flags |= F_HINT;
        }
        Vec3 at;
        float yaw = 0, pitch = -6;
        switch (phase) {
            case ARRIVAL -> at = EluWorld.ARRIVAL;
            case WAITING -> at = new Vec3(.5, 64, -232.5);
            case CORRIDOR -> at = new Vec3(.5, 64, -171.5);
            case ARCHIVES -> at = new Vec3(.5, 64, -121.5);
            case TRIBUNAL -> at = step >= 1 ? EluWorld.DEFENDANT : new Vec3(.5, 64, -82.5);
            case HUB -> {
                at = EluWorld.HUB_ARRIVAL;
                yaw = 90;
            }
            case FRAGMENT -> {
                at = EluWorld.FRAGMENT_ARRIVALS[d.fragment];
                yaw = -90;
            }
            case ELEVATOR -> {
                at = step >= 1 ? new Vec3(EluWorld.SHAFT_X, 64 + Math.min(58, ago * .15), EluWorld.SHAFT_Z) : EluWorld.TOWER_BASE;
                yaw = step >= 1 ? 120 : -90;
                pitch = step >= 1 ? 12 : -6;
            }
            case THEATER -> {
                at = new Vec3(EluWorld.SHAFT_X, EluWorld.TOWER_TOP + 1, 55.5);
                yaw = 180;
                pitch = 8;
            }
            case CONTROL -> at = new Vec3(EluWorld.SHAFT_X, EluWorld.TOWER_TOP + 1, 76.5);
            case DOOR -> at = EluWorld.BEFORE_DOOR;
            case GANTRY -> at = new Vec3(.5, 64, 40.5);
            case ATTEMPT, FAIL -> at = EluWorld.PLATFORM;
            default -> {
                at = EluWorld.SEAT;
                yaw = 180;
            }
        }
        if (p.isPassenger()) {
            p.stopRiding();
        }
        if (phase >= DOOR) {
            for (int ring = 0; ring <= Math.min(EluWorld.DOOR_R, phase == DOOR ? (ago - DOOR_OPENS) / 10 : EluWorld.DOOR_R); ring++) {
                EluWorld.openDoorRing(level, ring, level.random);
            }
        }
        if (phase >= GANTRY) {
            EluWorld.mendGantry(level);
        }
        if (phase == THRONE || phase == SUCCESS && ago >= 150) {
            EluWorld.tearLoom(level, 0, 400, level.random);
        }
        if (phase == THRONE) {
            EluWorld.raiseThrone(level, 20);
        }
        p.setNoGravity(phase == ELEVATOR && step >= 1);
        go(p, level, at, yaw, pitch);
        d.phase = phase;
        d.step = step;
        d.since = now - ago;
        d.phaseSince = now - ago;
        send(server, d);
    }
}
