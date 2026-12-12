package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.ozmek.Ozmek;
import com.waylays.arcanes.registry.ModEntities;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * Server-side checks run by CI for Ozmek: a monster with its attributes; each of its moves, forced with
 * {@link Ozmek#startMove}, goes through its wind-up, its blow and its recovery and back to rest on time, and does what
 * it is for (the punches and the jab hurt, the pirouette hurts everyone round it, the somersault comes down on its prey
 * five blocks away, the back flip leaps away, the dash covers ground); and a dead Ozmek lies a moment, for its fall to
 * play, then goes. Ozmeks and golems without free will; tests where something may leave the platform run apart.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class OzmekGameTests {
    private static final int START = 5;
    private static final int SLACK = 2;

    private OzmekGameTests() {}

    private static Ozmek ozmek(GameTestHelper helper, double x, double z) {
        return helper.spawnWithNoFreeWill(ModEntities.OZMEK.get(), new Vec3(x, 2, z));
    }

    private static IronGolem golem(GameTestHelper helper, double x, double z) {
        return helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new Vec3(x, 2, z));
    }

    private static boolean hurt(LivingEntity e) {
        return e.getHealth() < e.getMaxHealth();
    }

    private static void face(LivingEntity mob, LivingEntity target) {
        Vec3 d = target.getBoundingBox().getCenter().subtract(mob.getEyePosition());
        float yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
        mob.setYRot(yaw);
        mob.setYHeadRot(yaw);
        mob.setYBodyRot(yaw);
    }

    /**
     * Forces {@code move} at {@link #START} and records each phase with the tick it began; {@code done} then checks the
     * move went PREPARE, EXECUTE, RECOVER, NONE on time, plus whatever the test adds.
     */
    private static void play(GameTestHelper helper, Ozmek ozmek, LivingEntity target, Ozmek.Move move, Runnable more) {
        int prepare = moveTicks(move)[0], execute = moveTicks(move)[1], recover = moveTicks(move)[2];
        List<Ozmek.Phase> phases = new ArrayList<>();
        List<Integer> at = new ArrayList<>();
        int[] now = {-1};
        helper.onEachTick(() -> {
            now[0]++;
            if (now[0] == START) {
                face(ozmek, target);
                if (!ozmek.startMove(move, target)) {
                    helper.fail("Ozmek would not start " + move);
                }
            }
            if (now[0] >= START) {
                Ozmek.Phase phase = ozmek.getPhase();
                if ((phases.isEmpty() || phases.get(phases.size() - 1) != phase) && !phases.contains(Ozmek.Phase.NONE)) {
                    phases.add(phase);
                    at.add(now[0] - START);
                }
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(phases.contains(Ozmek.Phase.NONE), move + " not back to rest: " + phases + " at " + at);
            helper.assertTrue(phases.equals(List.of(Ozmek.Phase.PREPARE, Ozmek.Phase.EXECUTE, Ozmek.Phase.RECOVER, Ozmek.Phase.NONE)),
                    move + " did not go PREPARE, EXECUTE, RECOVER, NONE: " + phases);
            int[] expected = {0, prepare, prepare + execute, prepare + execute + recover};
            for (int i = 0; i < 4; i++) {
                helper.assertTrue(Math.abs(at.get(i) - expected[i]) <= SLACK, move + ": " + phases.get(i) + " began at " + at.get(i) + ", not " + expected[i]);
            }
            more.run();
        });
    }

    private static int[] moveTicks(Ozmek.Move move) {
        return switch (move) {
            case JAB -> new int[]{3, 6, 6};
            case FLURRY -> new int[]{8, 22, 10};
            case HEAVY -> new int[]{10, 10, 12};
            case SPIN -> new int[]{6, 12, 10};
            case FLIP -> new int[]{8, 16, 10};
            case BACKFLIP -> new int[]{3, 12, 4};
            case DASH -> new int[]{4, 8, 4};
            case NONE -> new int[]{0, 0, 0};
        };
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "ozmek")
    public static void ozmekIsAMonsterWithItsAttributes(GameTestHelper helper) {
        helper.assertTrue(ModEntities.OZMEK.get().getCategory() == MobCategory.MONSTER, "Ozmek is not a monster");
        Ozmek ozmek = ozmek(helper, 4.5, 4.5);
        helper.assertTrue(Math.abs(ozmek.getMaxHealth() - 34) < .01, "Ozmek has " + ozmek.getMaxHealth() + " health, not 34");
        helper.assertTrue(Math.abs(ozmek.getBbHeight() - 2.1) < .01 && Math.abs(ozmek.getBbWidth() - .65) < .01,
                "Ozmek is " + ozmek.getBbWidth() + " x " + ozmek.getBbHeight());
        helper.assertTrue(ozmek.getMove() == Ozmek.Move.NONE && ozmek.getPhase() == Ozmek.Phase.NONE, "a new Ozmek is not at rest");
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "ozmek", timeoutTicks = 50)
    public static void ozmekJabHits(GameTestHelper helper) {
        Ozmek ozmek = ozmek(helper, 4.5, 2.5);
        IronGolem golem = golem(helper, 4.5, 4.1);
        play(helper, ozmek, golem, Ozmek.Move.JAB, () -> helper.assertTrue(hurt(golem), "the jab missed"));
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "ozmek", timeoutTicks = 80)
    public static void ozmekFlurryHits(GameTestHelper helper) {
        Ozmek ozmek = ozmek(helper, 4.5, 2.5);
        IronGolem golem = golem(helper, 4.5, 4.3);
        play(helper, ozmek, golem, Ozmek.Move.FLURRY, () -> helper.assertTrue(hurt(golem), "the flurry missed"));
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "ozmek", timeoutTicks = 70)
    public static void ozmekHeavyPunchHits(GameTestHelper helper) {
        Ozmek ozmek = ozmek(helper, 4.5, 2.5);
        IronGolem golem = golem(helper, 4.5, 4.3);
        play(helper, ozmek, golem, Ozmek.Move.HEAVY, () -> helper.assertTrue(hurt(golem), "the heavy punch missed"));
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "ozmek_spin", timeoutTicks = 70)
    public static void ozmekPirouetteHitsAllRound(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Ozmek ozmek = ozmek(helper, 4.5, 4.5);
        IronGolem front = golem(helper, 4.5, 6.5);
        IronGolem back = golem(helper, 4.5, 2.5);
        play(helper, ozmek, front, Ozmek.Move.SPIN, () -> helper.assertTrue(hurt(front) && hurt(back),
                "the pirouette did not strike all round it (front " + hurt(front) + ", behind " + hurt(back) + ")"));
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "ozmek_flip", timeoutTicks = 80)
    public static void ozmekSomersaultComesDownOnItsPrey(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Ozmek ozmek = ozmek(helper, 4.5, 1.5);
        IronGolem golem = golem(helper, 4.5, 6.5);
        play(helper, ozmek, golem, Ozmek.Move.FLIP, () -> {
            helper.assertTrue(ozmek.distanceTo(golem) < 3, "the somersault came down " + ozmek.distanceTo(golem) + " blocks from its prey");
            helper.assertTrue(hurt(golem), "the heel drop missed");
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "ozmek_backflip", timeoutTicks = 60)
    public static void ozmekBackFlipLeapsAway(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Ozmek ozmek = ozmek(helper, 3.5, 3.5);
        IronGolem golem = golem(helper, 1.5, 1.5);
        double before = ozmek.distanceTo(golem);
        play(helper, ozmek, golem, Ozmek.Move.BACKFLIP, () -> helper.assertTrue(ozmek.distanceTo(golem) >= before + 3,
                "the back flip only went from " + before + " to " + ozmek.distanceTo(golem) + " blocks away"));
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "ozmek_dash", timeoutTicks = 60)
    public static void ozmekDashCoversGround(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Ozmek ozmek = ozmek(helper, 4.5, .5);
        IronGolem golem = golem(helper, 4.5, 8.5);
        double before = ozmek.distanceTo(golem);
        play(helper, ozmek, golem, Ozmek.Move.DASH, () -> helper.assertTrue(ozmek.distanceTo(golem) <= before - 2.5,
                "the dash only went from " + before + " to " + ozmek.distanceTo(golem) + " blocks away"));
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "ozmek", timeoutTicks = 60)
    public static void deadOzmekLiesForItsFallThenGoes(GameTestHelper helper) {
        Ozmek ozmek = ozmek(helper, 4.5, 4.5);
        helper.runAfterDelay(3, ozmek::kill);
        helper.runAfterDelay(3 + Ozmek.DEATH_TICKS - 4, () -> helper.assertTrue(!ozmek.isRemoved(), "dead Ozmek went before its fall played"));
        helper.runAfterDelay(3 + Ozmek.DEATH_TICKS + 6, () -> {
            helper.assertTrue(ozmek.isRemoved(), "dead Ozmek was still there after its fall");
            helper.succeed();
        });
    }
}
