package com.waylays.arcanes.debug;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.goblin.Goblin;
import com.waylays.arcanes.registry.ModEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * The client test's part for the goblin: one stands in front of the player (without a will of its own, so it only does
 * what it is told), an iron golem (without its will either) beside it for a target. The test checks the goblin is drawn
 * with its idle playing, then forces its moves one after another (stabs, a throw, a fan, a pin): during each wind-up
 * the game must be playing the wind-up's clip (with the knife, or the fan of knives, in hand for those), then the blow's
 * clip; then the goblin is killed and its fall must play. With {@code -Darcanes.shots=goblin} each is photographed. One
 * step after another, each a set number of ticks after the last. The world runs at a quarter of its pace meanwhile: a
 * wind-up lasts eight ticks, and on a slow machine the server, catching up, was past it before the client drew a frame.
 */
final class GoblinPhotos {
    private record Step(int after, Consumer<Minecraft> action) {}

    private static final float SLOW = 5, NORMAL = 20;
    private static final List<Step> STEPS = new ArrayList<>();
    private static int step = -1;
    private static int lastTick;
    private static boolean failed;
    @Nullable
    private static volatile UUID goblinId, golemId;

    private GoblinPhotos() {}

    /** Runs the next step when it is time; whether all are done. {@code fail} is told each failure. */
    static boolean run(Minecraft mc, int ticks, Consumer<String> fail) {
        if (step < 0) {
            plan(fail);
            step = 0;
            lastTick = ticks;
            pace(mc, SLOW);
        }
        if (step >= STEPS.size()) {
            return true;
        }
        Step next = STEPS.get(step);
        if (ticks - lastTick < next.after()) {
            return false;
        }
        lastTick = ticks;
        step++;
        // How far the server went while the client counted its ticks: the two should keep the same slow pace
        IntegratedServer clock = mc.getSingleplayerServer();
        if (clock != null) {
            ArcanesOublies.LOGGER.info("[GoblinPace] step {}: client tick {}, server tick {}, rate {}", step - 1, ticks, clock.getTickCount(), clock.tickRateManager().tickrate());
        }
        try {
            next.action().accept(mc);
        } catch (Throwable t) {
            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the goblin's step {}", step - 1, t);
            fail.accept("the goblin's step " + (step - 1) + " threw " + t);
            step = STEPS.size();
        }
        if (step >= STEPS.size()) {
            pace(mc, NORMAL);
            ArcanesOublies.LOGGER.info("[SmokeTest] goblin: {} steps done{}", STEPS.size(), failed ? " (with failures)" : "");
        }
        return step >= STEPS.size();
    }

    /** The world's ticks each second, on the server and so on its client. */
    private static void pace(Minecraft mc, float rate) {
        IntegratedServer server = mc.getSingleplayerServer();
        server.execute(() -> server.tickRateManager().setTickRate(rate));
    }

    private static void server(Minecraft mc, Consumer<ServerPlayer> action) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID id = mc.player.getUUID();
        server.execute(() -> {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) {
                action.accept(p);
            }
        });
    }

    @Nullable
    private static Entity serverEntity(ServerPlayer p, @Nullable UUID id) {
        return id == null ? null : p.serverLevel().getEntity(id);
    }

    /** The goblin as the client sees it. */
    @Nullable
    private static Goblin seen(Minecraft mc) {
        UUID id = goblinId;
        if (mc.level == null || id == null) {
            return null;
        }
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Goblin goblin && id.equals(e.getUUID())) {
                return goblin;
            }
        }
        return null;
    }

    private static void add(int after, Consumer<Minecraft> action) {
        STEPS.add(new Step(after, action));
    }

    private static void plan(Consumer<String> fail0) {
        Consumer<String> fail = msg -> {
            failed = true;
            fail0.accept(msg);
        };
        // A goblin just ahead and to the left, facing the player; a golem ahead to the right
        add(0, mc -> server(mc, p -> {
            ServerLevel level = p.serverLevel();
            Vec3 ahead = Vec3.directionFromRotation(0, p.getYRot());
            Vec3 right = new Vec3(-ahead.z, 0, ahead.x);
            Goblin goblin = ModEntities.GOBLIN.get().create(level);
            IronGolem golem = EntityType.IRON_GOLEM.create(level);
            if (goblin == null || golem == null) {
                return;
            }
            Vec3 at = p.position().add(ahead.scale(2.3)).add(right.scale(-.9));
            float yaw = (float) (Mth.atan2(ahead.x, -ahead.z) * Mth.RAD_TO_DEG);
            goblin.moveTo(at.x, p.getY(), at.z, yaw, 0);
            goblin.setYHeadRot(yaw);
            goblin.setYBodyRot(yaw);
            goblin.removeFreeWill();
            goblin.setPersistenceRequired();
            Vec3 g = p.position().add(ahead.scale(1.8)).add(right.scale(2.8));
            golem.moveTo(g.x, p.getY(), g.z, 0, 0);
            golem.removeFreeWill();
            level.addFreshEntity(goblin);
            level.addFreshEntity(golem);
            goblinId = goblin.getUUID();
            golemId = golem.getUUID();
        }));
        add(24, mc -> {
            Goblin goblin = seen(mc);
            if (goblin == null) {
                fail.accept("the goblin is not on the client");
                return;
            }
            if (!goblin.state("IDLE").isStarted()) {
                fail.accept("the goblin's idle does not play");
            }
            ClientSmokeTest.shot(mc, "goblin", "goblin_idle");
        });
        move(Goblin.Move.STABS, 8, 12, fail);
        move(Goblin.Move.THROW, 12, 10, fail);
        move(Goblin.Move.FAN, 16, 12, fail);
        move(Goblin.Move.PIN, 14, 10, fail);
        add(8, mc -> server(mc, p -> {
            Entity goblin = serverEntity(p, goblinId);
            if (goblin != null) {
                goblin.kill();
            }
        }));
        add(14, mc -> {
            Goblin goblin = seen(mc);
            if (goblin == null || !goblin.state("DEATH").isStarted()) {
                fail.accept("the dead goblin's fall does not play (" + (goblin == null ? "gone" : "not started") + ")");
            }
            ClientSmokeTest.shot(mc, "goblin", "goblin_death_1");
        });
        add(12, mc -> ClientSmokeTest.shot(mc, "goblin", "goblin_death_2"));
        add(20, mc -> {
            if (seen(mc) != null) {
                fail.accept("the dead goblin did not go after its fall");
            }
            server(mc, p -> {
                Entity golem = serverEntity(p, golemId);
                if (golem != null) {
                    golem.discard();
                }
            });
        });
    }

    /** Forces {@code move} on the goblin, checks and photographs its wind-up near its end, then its blow. */
    private static void move(Goblin.Move move, int prepare, int execute, Consumer<String> fail) {
        String name = move.name().toLowerCase(java.util.Locale.ROOT);
        add(6, mc -> server(mc, p -> {
            Entity goblin = serverEntity(p, goblinId);
            Entity golem = serverEntity(p, golemId);
            if (!(goblin instanceof Goblin g) || !(golem instanceof LivingEntity target) || !g.startMove(move, target)) {
                fail.accept("the goblin would not start " + move);
            }
        }));
        add(prepare - 2, mc -> {
            Goblin goblin = seen(mc);
            if (goblin == null || goblin.getMove() != move || goblin.getPhase() != Goblin.Phase.PREPARE) {
                fail.accept("the client does not see the goblin winding up " + move + " ("
                        + (goblin == null ? "gone" : goblin.getMove() + " " + goblin.getPhase()) + ")");
                return;
            }
            String clip = "PREPARE_" + move.name();
            if (!goblin.state(clip).isStarted()) {
                fail.accept("the wind-up clip of " + move + " does not play");
            }
            if ((move == Goblin.Move.THROW || move == Goblin.Move.PIN) && !goblin.showsHeldKnife()) {
                fail.accept("no knife in the goblin's hand in the wind-up of " + move);
            }
            if (move == Goblin.Move.FAN && !goblin.showsKnifeFan()) {
                fail.accept("no fan of knives in the goblin's hand in the wind-up of the fan");
            }
            ClientSmokeTest.shot(mc, "goblin", "goblin_" + name + "_windup");
        });
        add(6, mc -> {
            Goblin goblin = seen(mc);
            String clip = move.name();
            if (goblin == null || !goblin.state(clip).isStarted()) {
                fail.accept("the blow's clip of " + move + " does not play");
            }
            ClientSmokeTest.shot(mc, "goblin", "goblin_" + name);
        });
        add(execute + 20, mc -> {});
    }
}
