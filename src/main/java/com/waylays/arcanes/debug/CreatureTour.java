package com.waylays.arcanes.debug;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.merge.MergedAddon;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * Part of the client's photo tour, for what came with the merged addon, run instead of the spells with {@code -Darcanes.tour=creatures,mycelians,phalyndre,weapons}: each
 * creature stood before the player, the Mycelians at their work, Phalyndre's three scenes (the camera checked to be where the scene wants it), and the blows of the two
 * weapons under Epic Fight. Run again with Embeddium, Epic Fight and the others, to see what they do to them.
 */
final class CreatureTour {
    static final Set<String> WANTED = Set.of(System.getProperty("arcanes.tour", "").split(","));

    private record Step(int after, Consumer<Minecraft> what) {}

    private static final List<Step> STEPS = new ArrayList<>();
    private static int at, since;
    private static long frameFrom;
    private static int framesFrom;
    private static volatile Entity subject;

    private CreatureTour() {}

    static boolean wanted() {
        return WANTED.stream().anyMatch(s -> !s.isEmpty());
    }

    /** One tick of it; true once all of it is done. */
    static boolean tick(Minecraft mc, Consumer<String> fail) {
        if (STEPS.isEmpty()) {
            plan(fail);
        }
        if (at >= STEPS.size()) {
            return true;
        }
        if (++since < STEPS.get(at).after) {
            return false;
        }
        since = 0;
        try {
            STEPS.get(at++).what.accept(mc);
        } catch (Throwable t) {
            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL step {} of the creatures' tour", at - 1, t);
            fail.accept("step " + (at - 1) + " of the creatures' tour threw " + t);
        }
        return at >= STEPS.size();
    }

    private static void step(int after, Consumer<Minecraft> what) {
        STEPS.add(new Step(after, what));
    }

    private static void server(Minecraft mc, Consumer<ServerPlayer> what) {
        var server = mc.getSingleplayerServer();
        var id = mc.player.getUUID();
        server.execute(() -> {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            try {
                if (p != null) {
                    what.accept(p);
                }
            } catch (Throwable t) {
                ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the creatures' tour, on the server", t);
            }
        });
    }

    private static void clear(ServerPlayer p) {
        p.serverLevel().getEntities((Entity) null, p.getBoundingBox().inflate(200), e -> !(e instanceof Player)).forEach(Entity::discard);
        p.removeAllEffects();
        p.setHealth(p.getMaxHealth());
    }

    private static void plan(Consumer<String> fail) {
        step(20, mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = true;
        });
        if (WANTED.contains("creatures")) {
            creatures(fail);
        }
        if (WANTED.contains("crowd") || WANTED.contains("creatures")) {
            crowd();
        }
        if (WANTED.contains("mycelians")) {
            mycelians();
        }
        if (WANTED.contains("weapons")) {
            step(1, mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            com.waylays.arcanes.compat.epicfight.EfWeapons.tour((after, what) -> step(after, what::accept), CreatureTour::server, CreatureTour::shot, fail);
            step(1, mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        }
        if (WANTED.contains("phalyndre")) {
            phalyndre(fail);
        }
        step(5, mc -> mc.options.hideGui = false);
    }

    private static void shot(Minecraft mc, String name) {
        ClientSmokeTest.picture(mc, name);
    }

    private static void spawn(ServerPlayer p, EntityType<?> type, double far, boolean still) {
        clear(p);
        ClientSmokeTest.toPhotoFloor(p.serverLevel(), p);
        Entity e = type.create(p.serverLevel());
        Vec3 to = p.position().add(0, 0, far);
        e.moveTo(to.x, to.y, to.z, 180, 0);
        e.setYHeadRot(180);
        if (e instanceof Mob mob) {
            mob.yBodyRot = 180;
            mob.setNoAi(still);
        }
        p.serverLevel().addFreshEntity(e);
        subject = e;
    }

    // ---------------------------------------------------------------- each of them

    private static void creatures(Consumer<String> fail) {
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            var key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if (!key.getNamespace().equals(MergedAddon.CREATURES) || key.getPath().equals("thalmyr") || key.getPath().contains("phalyndre") || key.getPath().equals("depouille")) {
                continue;
            }
            AtomicReference<Boolean> lives = new AtomicReference<>(false);
            step(1, mc -> server(mc, p -> {
                Entity e = type.create(p.serverLevel());
                if (e instanceof Mob) {
                    lives.set(true);
                    spawn(p, type, 2.2 + Math.max(type.getWidth(), type.getHeight()) * 1.15, true);
                }
            }));
            step(6, mc -> {
                if (lives.get()) {
                    ClientSmokeTest.look(mc, 0, (float) Math.toDegrees(Math.atan2(1.62 - type.getHeight() * .5, 2.2 + Math.max(type.getWidth(), type.getHeight()) * 1.15)));
                    frameFrom = System.nanoTime();
                    framesFrom = ClientSmokeTest.frames();
                }
            });
            step(9, mc -> {
                if (lives.get()) {
                    int n = Math.max(1, ClientSmokeTest.frames() - framesFrom);
                    ArcanesOublies.LOGGER.info("[SmokeTest] creature {}: {} ms a frame", key.getPath(), Math.round((System.nanoTime() - frameFrom) / 1e5 / n) / 10f);
                    shot(mc, "mob_" + key.getPath());
                }
            });
        }
    }

    private static volatile boolean sampling;

    /** Looks at what {@code thread} is doing every few milliseconds, and says at the end where it was most often. */
    private static void whereTimeGoes(Thread thread) {
        sampling = true;
        Thread t = new Thread(() -> {
            java.util.Map<String, Integer> own = new java.util.HashMap<>(), top = new java.util.HashMap<>();
            int n = 0;
            while (sampling) {
                StackTraceElement[] at = thread.getStackTrace();
                if (at.length > 0) {
                    n++;
                    top.merge(at[0].getClassName() + "." + at[0].getMethodName(), 1, Integer::sum);
                    java.util.Set<String> seen = new java.util.HashSet<>();
                    for (StackTraceElement e : at) {
                        if (seen.add(e.getClassName() + "." + e.getMethodName())) {
                            own.merge(e.getClassName() + "." + e.getMethodName(), 1, Integer::sum);
                        }
                    }
                }
                try {
                    Thread.sleep(3);
                } catch (InterruptedException e) {
                    return;
                }
            }
            tell("in", own, n, 45);
            tell("at", top, n, 25);
        }, "where time goes");
        t.setDaemon(true);
        t.start();
    }

    private static void tell(String what, java.util.Map<String, Integer> count, int all, int most) {
        count.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(most)
                .forEach(e -> ArcanesOublies.LOGGER.info("[SmokeTest] time {} {}% {}", what, Math.round(e.getValue() * 1000f / Math.max(1, all)) / 10f, e.getKey()));
    }

    /** Thirty of them at once: what they cost. */
    private static void crowd() {
        step(1, mc -> server(mc, p -> {
            clear(p);
            ClientSmokeTest.toPhotoFloor(p.serverLevel(), p);
            String[] kinds = {"ecarlate_bastion", "raclemort_epee", "acranis_epee", "mycelien_garde", "demorphe", "icarion_augure", "vivroc_cuivre", "sarcochelys", "nebuleenne_capitaine", "skaldrim_cogneur"};
            for (int i = 0; i < 30; i++) {
                Entity e = BuiltInRegistries.ENTITY_TYPE.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MergedAddon.CREATURES, kinds[i % kinds.length])).create(p.serverLevel());
                e.moveTo(p.getX() - 9 + i % 7 * 3, p.getY(), p.getZ() + 5 + i / 7 * 2.4, 180, 0);
                e.setYHeadRot(180);
                ((Mob) e).setNoAi(true);
                p.serverLevel().addFreshEntity(e);
            }
        }));
        step(40, mc -> {
            ClientSmokeTest.look(mc, 0, 8);
            frameFrom = System.nanoTime();
            framesFrom = ClientSmokeTest.frames();
            whereTimeGoes(Thread.currentThread());
        });
        step(60, mc -> {
            sampling = false;
            ArcanesOublies.LOGGER.info("[SmokeTest] creature crowd of thirty: {} ms a frame",
                    Math.round((System.nanoTime() - frameFrom) / 1e5 / Math.max(1, ClientSmokeTest.frames() - framesFrom)) / 10f);
            shot(mc, "mob_crowd");
        });
    }

    // ---------------------------------------------------------------- the Mycelians at work

    private static void mycelians() {
        for (String kind : new String[] {"rejeton", "semeur", "pelerin", "souche", "voilee", "garde"}) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MergedAddon.CREATURES, "mycelien_" + kind));
            step(1, mc -> server(mc, p -> {
                p.setGameMode(GameType.SURVIVAL);
                spawn(p, type, 7, false);
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 2000, 4, false, false));
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 2000, 5, false, false));
                ((Mob) subject).setTarget(p);
            }));
            for (int i = 0; i < 6; i++) {
                int n = i;
                step(22, mc -> {
                    shot(mc, "myc_" + kind + "_" + n);
                    if (n < 5) {
                        server(mc, p -> ClientSmokeTest.toPhotoFloor(p.serverLevel(), p));
                    }
                });
                step(2, CreatureTour::face);
            }
        }
        step(1, mc -> server(mc, p -> {
            clear(p);
            p.setGameMode(GameType.CREATIVE);
        }));
    }

    /** The player looks at it. */
    private static void face(Minecraft mc) {
        Entity e = subject == null ? null : mc.level.getEntity(subject.getId());
        if (e != null) {
            Vec3 d = e.getBoundingBox().getCenter().subtract(mc.player.getEyePosition());
            ClientSmokeTest.look(mc, (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90, (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
        }
    }

    // ---------------------------------------------------------------- Phalyndre

    private static void phalyndre(Consumer<String> fail) {
        step(1, mc -> {
            mc.options.hideGui = false;
            server(mc, p -> {
                clear(p);
                p.setGameMode(GameType.CREATIVE);
                BlockPos ground = p.serverLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.blockPosition().offset(60, 0, 0));
                p.connection.teleport(ground.getX() + .5, ground.getY(), ground.getZ() + .5, 0, 0);
            });
        });
        step(60, mc -> server(mc, p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 4000, 4, false, false));
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MergedAddon.CREATURES, "phalyndre"));
            subject = type.spawn(p.serverLevel(), p.blockPosition().offset(0, 0, 6), MobSpawnType.SPAWN_EGG);
            ArcanesOublies.LOGGER.info("[SmokeTest] phalyndre: {}", subject);
        }));
        // Woken as the lamp of her arena wakes her
        step(40, mc -> server(mc, p -> {
            try {
                var brain = subject.getClass().getDeclaredField("brain");
                brain.setAccessible(true);
                Method wakes = brain.getType().getDeclaredMethod("wakes");
                wakes.setAccessible(true);
                wakes.invoke(brain.get(subject));
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }));
        scene("COMES", false, fail, 50, 150, 220, 272, 325, 400, 480);
        scene("ECLIPSE", true, fail, 40, 100, 180);
        scene("DIES", true, fail, 50, 150, 250, 340);
        step(60, mc -> server(mc, p -> {
            clear(p);
            p.setGameMode(GameType.CREATIVE);
        }));
    }

    private static int state(Entity e) throws ReflectiveOperationException {
        return (int) e.getClass().getMethod("stateTick").invoke(e);
    }

    /** One of its scenes: waited for (or begun), then seen at each of {@code when}, the camera where the scene puts it. */
    private static void scene(String name, boolean begun, Consumer<String> fail, int... when) {
        if (begun) {
            step(5, mc -> server(mc, p -> {
                try {
                    Class<?> states = Class.forName("fr.eclipse.creatures.entity.PhalState");
                    Method m = subject.getClass().getDeclaredMethod("state", states);
                    m.setAccessible(true);
                    for (Object s : states.getEnumConstants()) {
                        if (s.toString().equals(name)) {
                            m.invoke(subject, s);
                        }
                    }
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            }));
        }
        int[] waited = {0};
        for (int i = 0; i < when.length; i++) {
            int n = i;
            STEPS.add(new Step(1, new Consumer<>() {
                @Override
                public void accept(Minecraft mc) {
                    try {
                        Entity e = subject == null ? null : mc.level.getEntity(subject.getId());
                        Object now = e == null ? null : e.getClass().getMethod("state").invoke(e);
                        int t = e == null ? -1 : state(e);
                        boolean there = now != null && now.toString().equals(name);
                        if (!there || t < when[n]) {
                            if (++waited[0] > 700) {
                                fail.accept("Phalyndre's scene " + name + " did not get to " + when[n] + " (" + now + " at " + t + ", " + e + ")");
                                return;
                            }
                            // Again at the next tick
                            at--;
                            return;
                        }
                        var camera = mc.gameRenderer.getMainCamera();
                        Object shot = Class.forName("fr.eclipse.creatures.client.PhalCine").getMethod("shot", Entity.class, float.class)
                                .invoke(null, mc.player, mc.getTimer().getGameTimeDeltaPartialTick(true));
                        Vec3 want = shot == null ? null : (Vec3) shot.getClass().getMethod("at").invoke(shot);
                        ArcanesOublies.LOGGER.info("[SmokeTest] phalyndre {} at {}: camera {} {} {}, wanted {}, player {}, it {}", name, t, camera.getPosition(), camera.getYRot(), camera.getXRot(),
                                shot, mc.player.position(), e.position());
                        if (want == null) {
                            fail.accept("Phalyndre's scene " + name + " has no camera at " + t);
                        } else if (want.distanceTo(camera.getPosition()) > 3) {
                            fail.accept("Phalyndre's scene " + name + ": the camera is " + Math.round(want.distanceTo(camera.getPosition())) + " blocks away from where it should be at " + t);
                        }
                        shot(mc, "phal_" + name.toLowerCase(java.util.Locale.ROOT) + "_" + when[n]);
                    } catch (ReflectiveOperationException e) {
                        throw new IllegalStateException(e);
                    }
                }
            }));
        }
    }
}
