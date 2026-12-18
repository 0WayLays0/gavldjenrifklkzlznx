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
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.Set;
import java.util.UUID;

/**
 * An incursion's chosen one (game masters, {@code /incursion elu <player>}): while everyone else is held in the white of
 * the impact, the chosen one lives another end, told like a film (INSPIRED by the series Loki). Before the impact their
 * screen turns green, threads creeping over it; at the strike they are taken out of time, to the End of Time
 * ({@link EluWorld}):
 * <ol>
 * <li>ARRIVAL: the bureau's hall, its title; the way on lit as they walk (BUREAU): the corridor of clocks (which loops
 * once on itself), the archives of every world;</li>
 * <li>DOOR: the great door opens on the void: a long gantry to the loom weaving every world, failing;</li>
 * <li>GANTRY then ATTEMPT: they must reach it before it tears, then take hold of it: aim at its heart and hold the
 * use button while its threads throw their aim off. The first attempt always fails, the second one time in two, the
 * third (and any after) holds;</li>
 * <li>FAIL: it explodes, the gantry blown off into the void; time winds back (REWIND), and they are at the gantry's
 * start again;</li>
 * <li>SUCCESS: the threads turn green in their hands, they tear the loom apart, are lifted to its middle where a
 * throne rises, the branches gathered behind them (THRONE), crowned with horns; there they stay until the game
 * master's stop, then wake up with the others, the horned crown on their head.</li>
 * </ol>
 * Never hurt there; in adventure mode for the scene (the game mode given back after). Kept with the world: who is in it,
 * where they came from (where they go back to).
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class Elu {
    public static final int NONE = 0, ARRIVAL = 1, BUREAU = 2, DOOR = 3, GANTRY = 4, ATTEMPT = 5, FAIL = 6, SUCCESS = 7, THRONE = 8;
    /** Ticks: the arrival's film, the door's opening, an attempt's time (from the gantry's start), a failure, the success. */
    public static final int ARRIVAL_TIME = 200, DOOR_TIME = 140, ATTEMPT_TIME = 1800, FAIL_TIME = 170, REWIND_AT = 100, SUCCESS_TIME = 300;
    /** How far a hold must go to hold the loom, how far each attempt can get before it gives way. */
    private static final float GRIP_RATE = .0065f, GRIP_LOSS = .004f;
    /** How close (degrees) the aim must stay to the heart. */
    public static final float AIM = 13;

    private Elu() {}

    // ---------------------------------------------------------------- where it is at

    /** The scene now (sent to the chosen one's screen). */
    public record Scene(int phase, long since, int attempt, float grip, long deadline, boolean looped) implements CustomPacketPayload {
        public static final Type<Scene> TYPE = new Type<>(ArcanesOublies.id("elu_scene"));
        public static final StreamCodec<FriendlyByteBuf, Scene> CODEC = CustomPacketPayload.codec((s, b) -> {
            b.writeVarInt(s.phase);
            b.writeLong(s.since);
            b.writeVarInt(s.attempt);
            b.writeFloat(s.grip);
            b.writeLong(s.deadline);
            b.writeBoolean(s.looped);
        }, b -> new Scene(b.readVarInt(), b.readLong(), b.readVarInt(), b.readFloat(), b.readLong(), b.readBoolean()));
        public static final Scene IDLE = new Scene(NONE, 0, 0, 0, 0, false);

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

    /** Kept with the world. */
    public static final class Data extends SavedData {
        UUID who;
        int phase = NONE;
        long since, deadline, forImpact;
        int attempt, doorRing;
        float grip;
        boolean looped, lucky, holding, crowned;
        long heldAt;
        /** Where they came from, how they played. */
        String backDim = "";
        double backX, backY, backZ;
        float backYaw, backPitch;
        int backMode;
        /** Lines already told (so each is told once). */
        final Set<String> told = new java.util.HashSet<>();

        static Data load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
            Data d = new Data();
            if (tag.hasUUID("Who")) {
                d.who = tag.getUUID("Who");
            }
            d.phase = tag.getInt("Phase");
            d.since = tag.getLong("Since");
            d.deadline = tag.getLong("Deadline");
            d.forImpact = tag.getLong("ForImpact");
            d.attempt = tag.getInt("Attempt");
            d.lucky = tag.getBoolean("Lucky");
            d.crowned = tag.getBoolean("Crowned");
            d.looped = tag.getBoolean("Looped");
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
            tag.putLong("Since", since);
            tag.putLong("Deadline", deadline);
            tag.putLong("ForImpact", forImpact);
            tag.putInt("Attempt", attempt);
            tag.putBoolean("Lucky", lucky);
            tag.putBoolean("Crowned", crowned);
            tag.putBoolean("Looped", looped);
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

    private static Scene scene(Data d) {
        return new Scene(d.phase, d.since, d.attempt, d.grip, d.deadline, d.looped);
    }

    private static void send(MinecraftServer server, Data d) {
        d.setDirty();
        ServerPlayer p = d.who == null ? null : server.getPlayerList().getPlayer(d.who);
        if (p != null) {
            PacketDistributor.sendToPlayer(p, scene(d));
        }
    }

    private static void line(ServerPlayer p, Data d, String key) {
        line(p, d, key, "");
    }

    /** A line of the narration, told once. */
    private static void line(ServerPlayer p, Data d, String key, String arg) {
        boolean eachAttempt = key.startsWith("gantry") || key.startsWith("platform") || key.startsWith("fail");
        if (d.told.add(eachAttempt ? key + "#" + d.attempt : key)) {
            PacketDistributor.sendToPlayer(p, new Line("rp.arcanes_oublies.elu." + key, arg));
        }
    }

    private static void enter(MinecraftServer server, Data d, int phase, long now) {
        d.phase = phase;
        d.since = now;
        send(server, d);
    }

    // ---------------------------------------------------------------- the scene

    /** Each tick (from the incursion's): the scene begun at the strike, then run. */
    public static void tick(MinecraftServer server, Incursion.State s, long now) {
        Data d = data(server);
        EluWorld.tickDebris();
        if (d.phase == NONE) {
            if (s.on() && s.impact() > 0 && s.stop() == 0 && s.struck(now) && !s.elu().isEmpty() && d.forImpact != s.impact()
                    && now - s.impact() - Incursion.STRIKE < 200) {
                begin(server, s, d, now);
            }
            return;
        }
        ServerPlayer p = d.who == null ? null : server.getPlayerList().getPlayer(d.who);
        ServerLevel level = EluWorld.level(server);
        if (p == null || level == null) {
            return;
        }
        if (p.level() != level) {
            // Somehow out of it: back in, where the scene is
            p.teleportTo(level, safeSpot(d).x, safeSpot(d).y, safeSpot(d).z, 0, 0);
            return;
        }
        long t = now - d.since;
        RandomSource r = level.random;
        // Into the void: caught, put back where they should be
        if (p.getY() < 30 && d.phase != SUCCESS && d.phase != THRONE) {
            Vec3 at = safeSpot(d);
            p.teleportTo(level, at.x, at.y, at.z, 0, 0);
            p.resetFallDistance();
            PacketDistributor.sendToPlayer(p, new Line("rp.arcanes_oublies.elu.not_that_way", ""));
        }
        switch (d.phase) {
            case ARRIVAL -> {
                if (t == 40) {
                    line(p, d, "arrive.1");
                } else if (t == 120) {
                    line(p, d, "arrive.2");
                } else if (t >= ARRIVAL_TIME) {
                    line(p, d, "arrive.3");
                    enter(server, d, BUREAU, now);
                }
            }
            case BUREAU -> bureau(server, level, p, d, now, t);
            case DOOR -> {
                if (t % 10 == 0 && t / 10 <= EluWorld.DOOR_R) {
                    EluWorld.openDoorRing(level, (int) (t / 10), r);
                }
                if (t == 20) {
                    line(p, d, "door.1");
                }
                if (t >= DOOR_TIME) {
                    startAttempt(server, p, d, now, false);
                }
            }
            case GANTRY, ATTEMPT -> attempt(server, level, p, d, now, t);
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
                }
            }
            default -> {
            }
        }
    }

    /** The bureau: the lamps lit round them, the corridor looping once, lines as they go, the door when they reach it. */
    private static void bureau(MinecraftServer server, ServerLevel level, ServerPlayer p, Data d, long now, long t) {
        double z = p.getZ();
        if (t % 2 == 0) {
            EluWorld.lamps(level, z);
        }
        if (z > EluWorld.CORRIDOR_FROM + 1) {
            line(p, d, "corridor.1");
        }
        if (!d.looped && z > EluWorld.CORRIDOR_LOOP_AT && z < EluWorld.ARCHIVES_FROM) {
            // The corridor folds back on itself (the same walls every 16 blocks: nothing shows it but the glitch)
            d.looped = true;
            p.teleportTo(level, p.getX(), p.getY(), z - EluWorld.CORRIDOR_LOOP_BY, p.getYRot(), p.getXRot());
            EluWorld.lamps(level, z - EluWorld.CORRIDOR_LOOP_BY);
            line(p, d, "corridor.loop");
            send(server, d);
        }
        if (d.looped && z > -100 && z < EluWorld.ARCHIVES_FROM) {
            line(p, d, "corridor.2");
        }
        if (z > EluWorld.ARCHIVES_FROM + 2) {
            line(p, d, "archives.1");
        }
        if (z > EluWorld.ARCHIVES_FROM + 16) {
            line(p, d, "archives.2");
        }
        if (z > EluWorld.DOOR_NEAR) {
            enter(server, d, DOOR, now);
        }
        // Lost or lingering: a nudge now and then
        if (t > 0 && t % 1200 == 0) {
            PacketDistributor.sendToPlayer(p, new Line("rp.arcanes_oublies.elu.nudge", ""));
        }
    }

    private static void startAttempt(MinecraftServer server, ServerPlayer p, Data d, long now, boolean rewound) {
        ServerLevel level = EluWorld.level(server);
        if (rewound && level != null) {
            Vec3 at = EluWorld.GANTRY_START;
            p.teleportTo(level, at.x, at.y, at.z, 0, 0);
            p.setDeltaMovement(Vec3.ZERO);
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
    private static void attempt(MinecraftServer server, ServerLevel level, ServerPlayer p, Data d, long now, long t) {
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
        p.teleportTo(level, at.x, at.y, at.z, 180, -8);
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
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
    private static Vec3 safeSpot(Data d) {
        return switch (d.phase) {
            case ARRIVAL, BUREAU -> EluWorld.ARRIVAL;
            case DOOR -> new Vec3(.5, 64, -30.5);
            case GANTRY, ATTEMPT, FAIL -> EluWorld.GANTRY_START;
            default -> EluWorld.SEAT;
        };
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
        d.who = who;
        d.backDim = p.level().dimension().location().toString();
        d.backX = p.getX();
        d.backY = p.getY();
        d.backZ = p.getZ();
        d.backYaw = p.getYRot();
        d.backPitch = p.getXRot();
        d.backMode = p.gameMode.getGameModeForPlayer().getId();
        d.attempt = 1;
        d.lucky = level.random.nextBoolean();
        d.looped = false;
        d.crowned = false;
        d.told.clear();
        if (p.isPassenger()) {
            p.stopRiding();
        }
        Vec3 at = EluWorld.ARRIVAL;
        p.teleportTo(level, at.x, at.y, at.z, 0, 0);
        if (!p.isSpectator()) {
            p.setGameMode(GameType.ADVENTURE);
        }
        p.removeAllEffects();
        p.clearFire();
        p.setHealth(p.getMaxHealth());
        enter(server, d, ARRIVAL, now);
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

    /** For the tests: the scene put straight at {@code phase} (and its attempt), {@code ago} ticks into it. */
    public static void testAt(ServerPlayer p, int phase, int attempt, long ago) {
        MinecraftServer server = p.server;
        Data d = data(server);
        ServerLevel level = EluWorld.level(server);
        if (level == null) {
            return;
        }
        long now = server.overworld().getGameTime();
        if (d.phase == NONE) {
            EluWorld.build(level);
            d.backDim = p.level().dimension().location().toString();
            d.backX = p.getX();
            d.backY = p.getY();
            d.backZ = p.getZ();
            d.backMode = p.gameMode.getGameModeForPlayer().getId();
            d.told.clear();
        }
        d.who = p.getUUID();
        d.attempt = attempt;
        d.grip = phase == ATTEMPT ? .55f : 0;
        d.deadline = now + ATTEMPT_TIME - ago;
        Vec3 at = switch (phase) {
            case ARRIVAL -> EluWorld.ARRIVAL;
            case BUREAU -> new Vec3(.5, 64, -100.5);
            case DOOR -> new Vec3(.5, 64, -33.5);
            case GANTRY -> new Vec3(.5, 64, 40.5);
            case ATTEMPT, FAIL -> EluWorld.PLATFORM;
            default -> EluWorld.SEAT;
        };
        if (p.isPassenger()) {
            p.stopRiding();
        }
        // The world as it would be by then: the door open as far as it got, the gantry whole, the loom torn apart
        if (phase >= DOOR) {
            for (int ring = 0; ring <= Math.min(EluWorld.DOOR_R, phase == DOOR ? ago / 10 : EluWorld.DOOR_R); ring++) {
                EluWorld.openDoorRing(level, (int) ring, level.random);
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
        // Facing the way on (the throne faces back towards the gantry)
        p.teleportTo(level, at.x, at.y, at.z, phase >= SUCCESS ? 180 : 0, -6);
        d.phase = phase;
        d.since = now - ago;
        send(server, d);
    }
}
