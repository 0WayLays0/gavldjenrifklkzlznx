package com.waylays.arcanes.gametest;

import com.google.gson.JsonObject;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.creature.CreatureMob;
import com.waylays.arcanes.entity.creature.CreatureProfiles;
import com.waylays.arcanes.entity.umbrelin.UmbrelinFighter;
import com.waylays.arcanes.entity.umbrelin.UmbrelinProtector;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.spells.SpellUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * Server-side checks run by CI for the Umbrelins: two slow, tough monsters, the Protector stronger than the Fighter and
 * both quick to dodge; each of their moves, forced with {@link CreatureMob#startMove}, goes through its wind-up, its
 * blow and its recovery and back to rest on time, and does what it is for; Umbrelins never hurt one another; a dead one
 * lies a moment, for its fall to play, then goes; and a profile set as /arcanes creature sets one (its stats, a move turned off)
 * changes the creatures of that kind, and clearing it gives them back their own design. Umbrelins and their targets
 * without free will; tests where something may leave the platform, or that change a profile, run apart.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class UmbrelinGameTests {
    private static final int START = 5;
    private static final int SLACK = 2;

    private UmbrelinGameTests() {}

    private static UmbrelinFighter fighter(GameTestHelper helper, double x, double z) {
        return helper.spawnWithNoFreeWill(ModEntities.UMBRELIN_FIGHTER.get(), new Vec3(x, 2, z));
    }

    private static UmbrelinProtector protector(GameTestHelper helper, double x, double z) {
        return helper.spawnWithNoFreeWill(ModEntities.UMBRELIN_PROTECTOR.get(), new Vec3(x, 2, z));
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
     * Forces the move {@code id} at {@link #START} and records each phase with the tick it began; then checks the move
     * went PREPARE, EXECUTE, RECOVER, NONE on time, plus whatever the test adds.
     */
    private static void play(GameTestHelper helper, CreatureMob mob, LivingEntity target, String id, Runnable more) {
        CreatureMob.MoveDef m = mob.move(id);
        if (m == null) {
            helper.fail(mob.getType().getDescriptionId() + " has no move " + id);
            return;
        }
        int prepare = mob.prepare(m), execute = m.execute(), recover = mob.recover(m);
        List<CreatureMob.Phase> phases = new ArrayList<>();
        List<Integer> at = new ArrayList<>();
        int[] now = {-1};
        helper.onEachTick(() -> {
            now[0]++;
            if (now[0] == START) {
                face(mob, target);
                if (!mob.startMove(id, target)) {
                    helper.fail("would not start " + id);
                }
            }
            if (now[0] >= START) {
                CreatureMob.Phase phase = mob.getPhase();
                if ((phases.isEmpty() || phases.get(phases.size() - 1) != phase) && !phases.contains(CreatureMob.Phase.NONE)) {
                    phases.add(phase);
                    at.add(now[0] - START);
                }
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(phases.contains(CreatureMob.Phase.NONE), id + " not back to rest: " + phases + " at " + at);
            helper.assertTrue(phases.equals(List.of(CreatureMob.Phase.PREPARE, CreatureMob.Phase.EXECUTE, CreatureMob.Phase.RECOVER, CreatureMob.Phase.NONE)),
                    id + " did not go PREPARE, EXECUTE, RECOVER, NONE: " + phases);
            int[] expected = {0, prepare, prepare + execute, prepare + execute + recover};
            for (int i = 0; i < 4; i++) {
                helper.assertTrue(Math.abs(at.get(i) - expected[i]) <= SLACK, id + ": " + phases.get(i) + " began at " + at.get(i) + ", not " + expected[i]);
            }
            more.run();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbrelin")
    public static void umbrelinsAreSlowToughMonsters(GameTestHelper helper) {
        helper.assertTrue(ModEntities.UMBRELIN_FIGHTER.get().getCategory() == MobCategory.MONSTER, "the Fighter is not a monster");
        helper.assertTrue(ModEntities.UMBRELIN_PROTECTOR.get().getCategory() == MobCategory.MONSTER, "the Protector is not a monster");
        UmbrelinFighter f = fighter(helper, 2.5, 4.5);
        UmbrelinProtector p = protector(helper, 6.5, 4.5);
        helper.assertTrue(Math.abs(f.getMaxHealth() - 70) < .01, "the Fighter has " + f.getMaxHealth() + " health, not 70");
        helper.assertTrue(Math.abs(p.getMaxHealth() - 110) < .01, "the Protector has " + p.getMaxHealth() + " health, not 110");
        helper.assertTrue(p.getAttributeValue(Attributes.ARMOR) > f.getAttributeValue(Attributes.ARMOR)
                && p.getAttributeValue(Attributes.ATTACK_DAMAGE) > f.getAttributeValue(Attributes.ATTACK_DAMAGE), "the Protector is not stronger than the Fighter");
        helper.assertTrue(f.getAttributeValue(Attributes.MOVEMENT_SPEED) < .23 && p.getAttributeValue(Attributes.MOVEMENT_SPEED) < .23, "Umbrelins are not slow");
        helper.assertTrue(f.dodgeChance() >= .3 && p.dodgeChance() > f.dodgeChance(), "Umbrelins do not dodge often enough: " + f.dodgeChance() + ", " + p.dodgeChance());
        helper.assertTrue(f.getPhase() == CreatureMob.Phase.NONE && p.getPhase() == CreatureMob.Phase.NONE, "a new Umbrelin is not at rest");
        helper.assertTrue(f.moves().size() == 5 && p.moves().size() == 5, "an Umbrelin does not have its five moves");
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbrelin")
    public static void umbrelinsAreAllies(GameTestHelper helper) {
        UmbrelinFighter f = fighter(helper, 2.5, 4.5);
        UmbrelinProtector p = protector(helper, 6.5, 4.5);
        helper.assertTrue(SpellUtil.isAlly(f, p) && SpellUtil.isAlly(p, f), "Umbrelins are not allies");
        helper.assertFalse(f.strike(p, 5, 0), "a Fighter's blow hurt a Protector");
        helper.assertFalse(hurt(p), "the Protector was hurt by its ally");
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbrelin", timeoutTicks = 60)
    public static void fighterThrustHits(GameTestHelper helper) {
        UmbrelinFighter f = fighter(helper, 4.5, 2.5);
        IronGolem golem = golem(helper, 4.5, 5.0);
        play(helper, f, golem, "THRUST", () -> helper.assertTrue(hurt(golem), "the thrust missed"));
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbrelin_sweep", timeoutTicks = 70)
    public static void fighterSweepCutsBoth(GameTestHelper helper) {
        UmbrelinFighter f = fighter(helper, 4.5, 2.5);
        IronGolem left = golem(helper, 2.6, 4.6);
        IronGolem right = golem(helper, 6.4, 4.6);
        play(helper, f, left, "SWEEP", () -> helper.assertTrue(hurt(left) && hurt(right), "the sweep did not cut both golems"));
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbrelin_slam", timeoutTicks = 80)
    public static void fighterSlamHits(GameTestHelper helper) {
        UmbrelinFighter f = fighter(helper, 4.5, 2.5);
        IronGolem golem = golem(helper, 4.5, 5.0);
        play(helper, f, golem, "SLAM", () -> helper.assertTrue(hurt(golem), "the slam missed"));
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbrelin_lunge", timeoutTicks = 70)
    public static void fighterLungeClosesIn(GameTestHelper helper) {
        UmbrelinFighter f = fighter(helper, 4.5, 1.5);
        IronGolem golem = golem(helper, 4.5, 7.5);
        double z0 = f.getZ();
        play(helper, f, golem, "LUNGE", () -> {
            helper.assertTrue(f.getZ() - z0 > 2, "the lunge covered only " + (f.getZ() - z0) + " blocks");
            helper.assertTrue(hurt(golem), "the lunge did not strike");
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbrelin_spears", timeoutTicks = 80)
    public static void fighterRuneSpearsReachAfar(GameTestHelper helper) {
        UmbrelinFighter f = fighter(helper, 4.5, 1.0);
        IronGolem golem = golem(helper, 4.5, 7.5);
        play(helper, f, golem, "RUNE_SPEARS", () -> helper.assertTrue(hurt(golem), "no rune spear reached the golem"));
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbrelin", timeoutTicks = 60)
    public static void protectorReapHits(GameTestHelper helper) {
        UmbrelinProtector p = protector(helper, 4.5, 2.5);
        IronGolem golem = golem(helper, 4.5, 5.0);
        play(helper, p, golem, "REAP", () -> helper.assertTrue(hurt(golem), "the reap missed"));
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbrelin_whirl", timeoutTicks = 70)
    public static void protectorWhirlCutsAllRound(GameTestHelper helper) {
        UmbrelinProtector p = protector(helper, 4.5, 4.5);
        IronGolem front = golem(helper, 4.5, 7.0);
        IronGolem back = golem(helper, 4.5, 2.0);
        play(helper, p, front, "WHIRL", () -> helper.assertTrue(hurt(front) && hurt(back), "the whirl did not cut all round"));
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbrelin_grasp", timeoutTicks = 70)
    public static void protectorGraspDragsItsPreyIn(GameTestHelper helper) {
        UmbrelinProtector p = protector(helper, 4.5, 1.0);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(4.5, 2, 8.0));
        double gap0 = p.distanceTo(pig);
        play(helper, p, pig, "GRASP", () -> {
            helper.assertTrue(hurt(pig), "the hand of shadow did not seize the pig");
            helper.assertTrue(gap0 - p.distanceTo(pig) > 1.5, "the pig was dragged only " + (gap0 - p.distanceTo(pig)) + " blocks");
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbrelin", timeoutTicks = 60)
    public static void protectorWardShieldsItsAllies(GameTestHelper helper) {
        UmbrelinProtector p = protector(helper, 4.5, 4.5);
        UmbrelinFighter f = fighter(helper, 2.0, 4.5);
        IronGolem golem = golem(helper, 7.5, 7.5);
        play(helper, p, golem, "WARD", () -> helper.assertTrue(p.hasEffect(MobEffects.ABSORPTION) && f.hasEffect(MobEffects.ABSORPTION)
                && !golem.hasEffect(MobEffects.ABSORPTION), "the ward did not shield the Umbrelins (and only them)"));
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbrelin_nova", timeoutTicks = 80)
    public static void protectorNovaBurstsAllRound(GameTestHelper helper) {
        UmbrelinProtector p = protector(helper, 4.5, 4.5);
        IronGolem front = golem(helper, 4.5, 7.5);
        IronGolem side = golem(helper, 1.5, 4.5);
        play(helper, p, front, "NOVA", () -> helper.assertTrue(hurt(front) && hurt(side), "the nova did not burst all round"));
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbrelin", timeoutTicks = 80)
    public static void deadUmbrelinFallsThenGoes(GameTestHelper helper) {
        UmbrelinFighter f = fighter(helper, 4.5, 4.5);
        int[] now = {0};
        f.kill();
        helper.onEachTick(() -> {
            now[0]++;
            if (now[0] == 20) {
                helper.assertFalse(f.isRemoved(), "the dead Fighter went before its fall played");
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(now[0] > 20, "too soon");
            helper.assertTrue(f.isRemoved(), "the dead Fighter is still there");
        });
    }

    /** A profile (as /arcanes creature saves it) sets the Fighters' health and turns their thrust off; cleared, they are themselves again. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "creature_profile", timeoutTicks = 60)
    public static void profileChangesTheCreature(GameTestHelper helper) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(ModEntities.UMBRELIN_FIGHTER.get());
        JsonObject json = new JsonObject();
        JsonObject stats = new JsonObject();
        stats.addProperty("health", 50);
        json.add("stats", stats);
        JsonObject moves = new JsonObject();
        JsonObject thrust = new JsonObject();
        thrust.addProperty("enabled", false);
        moves.add("THRUST", thrust);
        json.add("moves", moves);
        json.addProperty("dodge", 0);
        CreatureProfiles.set(id, json);
        UmbrelinFighter f = fighter(helper, 4.5, 2.5);
        IronGolem golem = golem(helper, 4.5, 5.0);
        int[] now = {0};
        boolean[] cleared = {false};
        helper.onEachTick(() -> {
            now[0]++;
            if (now[0] == 5) {
                helper.assertTrue(Math.abs(f.getMaxHealth() - 50) < .01, "the profile did not set the health: " + f.getMaxHealth());
                helper.assertTrue(f.dodgeChance() == 0, "the profile did not set the dodge");
                helper.assertFalse(f.startMove("THRUST", golem), "a move turned off was started");
                CreatureProfiles.set(id, new JsonObject());
                cleared[0] = true;
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(cleared[0], "not cleared yet");
            helper.assertTrue(Math.abs(f.getMaxHealth() - 70) < .01, "clearing the profile did not give the health back: " + f.getMaxHealth());
            helper.assertTrue(Math.abs(f.dodgeChance() - .35) < 1.0E-6, "clearing the profile did not give the dodge back");
        });
    }
}
