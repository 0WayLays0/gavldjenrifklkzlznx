package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.goblin.Goblin;
import com.waylays.arcanes.registry.ModAttributes;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.spells.SpellUtil;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Server-side checks run by CI for the goblin: a monster with the attributes it was given; each of its moves, forced
 * with {@link Goblin#startMove}, goes through its wind-up, its blow and its recovery on time and back to rest (never
 * stuck), and does what it is for (the stabs leave the golem bleeding, the knives fly true, the pin pins, the flank
 * gets behind, the evade leaps far back); a blow during a wind-up breaks it off; one goblin's knives fly through
 * another unharmed; left to itself with a foe, a goblin fights with more than one move; and a dead goblin lies a moment,
 * for its fall to play, then goes. Goblins without free will only move when told; victims are iron golems without free
 * will (tall: knives aimed at their chest cannot miss them high or low). Tests whose knives or creatures may leave the
 * platform run in batches of their own.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class GoblinGameTests {
    // Test coordinates: y=1 is the platform's floor block, entities stand at y=2; the platform is 9 x 9

    /** The tick of the test a forced move is asked for: the creatures have settled on the floor by then. */
    private static final int START = 5;
    /** How many ticks early or late a phase may begin against the timings the goblin was given. */
    private static final int SLACK = 2;
    /** Ticks a test waits past a move's whole length before calling the goblin stuck. */
    private static final int MARGIN = 25;

    private GoblinGameTests() {}

    /** A move's wind-up, blow and recovery, in ticks (the goblin's design). */
    private record Timing(int prepare, int execute, int recover) {
        int total() {
            return prepare + execute + recover;
        }
    }

    private static Timing timing(Goblin.Move move) {
        return switch (move) {
            case STRIKE -> new Timing(5, 8, 10);
            case STABS -> new Timing(8, 12, 14);
            case THROW -> new Timing(12, 10, 10);
            case FAN -> new Timing(16, 12, 16);
            case PIN -> new Timing(14, 10, 6);
            case FLANK -> new Timing(10, 10, 14);
            case EVADE -> new Timing(4, 12, 6);
            case NONE -> new Timing(0, 0, 0);
        };
    }

    /** The ticks a test of one forced move gets. */
    private static final int STRIKE_TIMEOUT = 5 + 23 + 25;
    private static final int STABS_TIMEOUT = 5 + 34 + 25;
    private static final int THROW_TIMEOUT = 5 + 32 + 25;
    private static final int FAN_TIMEOUT = 5 + 44 + 25;
    private static final int PIN_TIMEOUT = 5 + 30 + 25;
    private static final int FLANK_TIMEOUT = 5 + 34 + 25;
    private static final int EVADE_TIMEOUT = 5 + 22 + 25;

    private static boolean hurt(LivingEntity e) {
        return e.getHealth() < e.getMaxHealth();
    }

    /** A goblin without free will: it does nothing unless a move is forced on it. */
    private static Goblin goblin(GameTestHelper helper, double x, double z) {
        return helper.spawnWithNoFreeWill(ModEntities.GOBLIN.get(), new Vec3(x, 2, z));
    }

    private static IronGolem golem(GameTestHelper helper, double x, double z) {
        return helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new Vec3(x, 2, z));
    }

    /** Turns {@code mob} (body, head and look) toward the middle of {@code target}: a new creature faces a few random degrees off. */
    private static void face(LivingEntity mob, LivingEntity target) {
        Vec3 d = target.getBoundingBox().getCenter().subtract(mob.getEyePosition());
        float yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
        float pitch = (float) (-Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
        mob.setYRot(yaw);
        mob.setYHeadRot(yaw);
        mob.setYBodyRot(yaw);
        mob.setXRot(pitch);
    }

    private static boolean near(double value, double expected) {
        return Math.abs(value - expected) < 1.0E-3;
    }

    /**
     * Steps run at set ticks of the test, then the watches run every tick, all from one task: tasks added to the test
     * while its tasks run could be skipped, and tasks due on the same tick run in no set order.
     */
    private static final class Script {
        private final Map<Integer, List<Runnable>> steps = new HashMap<>();
        private final List<Runnable> watches = new ArrayList<>();
        /** Ticks since the test began. */
        private int now = -1;

        Script(GameTestHelper helper) {
            helper.onEachTick(this::tick);
        }

        Script at(int tick, Runnable step) {
            steps.computeIfAbsent(tick, k -> new ArrayList<>()).add(step);
            return this;
        }

        Script watch(Runnable watch) {
            watches.add(watch);
            return this;
        }

        int now() {
            return now;
        }

        private void tick() {
            now++;
            for (Runnable step : steps.getOrDefault(now, List.of())) {
                step.run();
            }
            for (Runnable watch : watches) {
                watch.run();
            }
        }
    }

    /**
     * A move forced on a goblin at a set tick, and each phase it then went through with the tick it began (counted
     * from the tick the move was asked for).
     */
    private static final class MoveWatch {
        private final GameTestHelper helper;
        private final Script script;
        private final Goblin goblin;
        private final Goblin.Move move;
        private final Timing timing;
        private final int askedAt;
        private final List<Goblin.Phase> phases = new ArrayList<>();
        private final List<Integer> began = new ArrayList<>();
        private boolean asked;

        MoveWatch(GameTestHelper helper, Script script, Goblin goblin, Goblin.Move move, LivingEntity target, int askedAt) {
            this.helper = helper;
            this.script = script;
            this.goblin = goblin;
            this.move = move;
            this.timing = timing(move);
            this.askedAt = askedAt;
            script.at(askedAt, () -> {
                face(goblin, target);
                if (!goblin.startMove(move, target)) {
                    helper.fail("the goblin would not start " + move + " (phase " + goblin.getPhase() + ", cooldown " + goblin.cooldown(move) + ")");
                }
                asked = true;
                sample();
            });
            script.watch(this::sample);
        }

        private void sample() {
            if (!asked) {
                return;
            }
            Goblin.Phase phase = goblin.getPhase();
            if (phases.isEmpty() || phases.get(phases.size() - 1) != phase) {
                // A move of its own after this one does not count: the forced move is over once it is back to rest
                if (!phases.isEmpty() && phases.get(phases.size() - 1) == Goblin.Phase.NONE) {
                    return;
                }
                phases.add(phase);
                began.add(script.now() - askedAt);
            }
        }

        /** The tick (after the move was asked for) the phase began, or -1 if it never did. */
        int began(Goblin.Phase phase) {
            int i = phases.indexOf(phase);
            return i < 0 ? -1 : began.get(i);
        }

        private String history() {
            StringBuilder out = new StringBuilder();
            for (int i = 0; i < phases.size(); i++) {
                out.append(i == 0 ? "" : ", ").append(phases.get(i)).append(" at ").append(began.get(i));
            }
            return out.toString();
        }

        /** Throws until the move is back to rest, then unless it played out on time. */
        void assertPlayedOut() {
            int since = script.now() - askedAt;
            helper.assertTrue(asked && !phases.isEmpty() && phases.get(phases.size() - 1) == Goblin.Phase.NONE && phases.size() > 1,
                    move + " still not back to rest " + since + " ticks after it was asked for (its whole length is " + timing.total()
                            + " ticks): " + history());
            helper.assertTrue(phases.equals(List.of(Goblin.Phase.PREPARE, Goblin.Phase.EXECUTE, Goblin.Phase.RECOVER, Goblin.Phase.NONE))
                    && began.get(0) == 0, move + " did not go PREPARE (at once), EXECUTE, RECOVER, NONE: " + history());
            assertBegan(Goblin.Phase.EXECUTE, timing.prepare());
            assertBegan(Goblin.Phase.RECOVER, timing.prepare() + timing.execute());
            assertBegan(Goblin.Phase.NONE, timing.total());
        }

        private void assertBegan(Goblin.Phase phase, int expected) {
            int at = began(phase);
            helper.assertTrue(Math.abs(at - expected) <= SLACK, move + ": " + phase + " began " + at + " ticks after the move was asked for, not "
                    + expected + " (" + history() + ")");
        }
    }

    // ---------------------------------------------------------------- the creature

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "goblin_melee")
    public static void goblinIsAMonsterWithItsAttributes(GameTestHelper helper) {
        helper.assertTrue(ModEntities.GOBLIN.get().getCategory() == MobCategory.MONSTER, "the goblin is not a monster");
        Goblin goblin = goblin(helper, 2.5, 4.5);
        Goblin other = goblin(helper, 6.5, 4.5);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(4.5, 2, 7.5));
        Map<Holder<Attribute>, Double> expected = Map.of(Attributes.MAX_HEALTH, 22.0, Attributes.ARMOR, 2.0, Attributes.MOVEMENT_SPEED, .3,
                Attributes.ATTACK_DAMAGE, 2.5, Attributes.ATTACK_KNOCKBACK, .2, Attributes.FOLLOW_RANGE, 24.0, ModAttributes.PHYSICAL_SPELL_POWER, .6);
        for (Map.Entry<Holder<Attribute>, Double> attribute : expected.entrySet()) {
            AttributeInstance instance = goblin.getAttribute(attribute.getKey());
            String name = attribute.getKey().unwrapKey().map(key -> key.location().toString()).orElse("?");
            helper.assertTrue(instance != null && near(instance.getBaseValue(), attribute.getValue()), "the goblin's " + name
                    + " is " + (instance == null ? "missing" : instance.getBaseValue()) + ", not " + attribute.getValue());
        }
        helper.assertTrue(near(goblin.getHealth(), 22), "a new goblin has " + goblin.getHealth() + " health, not 22");
        helper.assertTrue(Math.abs(goblin.getBbHeight() - 1.35) < .01 && Math.abs(goblin.getBbWidth() - .6) < .01,
                "the goblin is " + goblin.getBbWidth() + " x " + goblin.getBbHeight() + ", not .6 x 1.35");
        helper.assertTrue(goblin.getMove() == Goblin.Move.NONE && goblin.getPhase() == Goblin.Phase.NONE && !goblin.isRunning(),
                "a new goblin is not at rest (" + goblin.getMove() + ", " + goblin.getPhase() + ")");
        for (Goblin.Move move : Goblin.Move.values()) {
            if (move != Goblin.Move.NONE) {
                helper.assertTrue(goblin.cooldown(move) == 0, "a new goblin must wait " + goblin.cooldown(move) + " ticks before " + move);
            }
        }
        helper.assertTrue(SpellUtil.isAlly(goblin, other) && SpellUtil.isAlly(other, goblin), "a goblin's knives and blows would hurt another goblin");
        helper.assertTrue(!SpellUtil.isAlly(goblin, pig), "a goblin's knives and blows would spare a pig");
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "goblin_melee", timeoutTicks = 50)
    public static void deadGoblinLiesForItsFallThenGoes(GameTestHelper helper) {
        Goblin goblin = goblin(helper, 4.5, 4.5);
        int killedAt = 3;
        helper.assertTrue(Goblin.DEATH_TICKS > 20, "the goblin goes after " + Goblin.DEATH_TICKS + " ticks dead, before its 1.5 s fall has played");
        helper.runAfterDelay(killedAt, goblin::kill);
        helper.runAfterDelay(killedAt + Goblin.DEATH_TICKS - 4, () -> {
            helper.assertTrue(goblin.isDeadOrDying(), "the goblin did not die");
            helper.assertTrue(!goblin.isRemoved(), "the dead goblin went before its fall played (" + (Goblin.DEATH_TICKS - 4) + " ticks)");
        });
        helper.runAfterDelay(killedAt + Goblin.DEATH_TICKS + 6, () -> {
            helper.assertTrue(goblin.isRemoved(), "the dead goblin was still there " + (Goblin.DEATH_TICKS + 6) + " ticks after it died");
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- melee

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "goblin_melee", timeoutTicks = STRIKE_TIMEOUT)
    public static void strikeHitsWhatIsInReach(GameTestHelper helper) {
        Goblin goblin = goblin(helper, 4.5, 2.5);
        IronGolem golem = golem(helper, 4.5, 4.1);
        face(goblin, golem);
        MoveWatch strike = new MoveWatch(helper, new Script(helper), goblin, Goblin.Move.STRIKE, golem, START);
        helper.succeedWhen(() -> {
            strike.assertPlayedOut();
            helper.assertTrue(hurt(golem), "the strike missed the golem in reach");
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "goblin_melee", timeoutTicks = STABS_TIMEOUT)
    public static void stabsLeaveTheVictimBleeding(GameTestHelper helper) {
        Goblin goblin = goblin(helper, 4.5, 2.0);
        IronGolem golem = golem(helper, 4.5, 4.0);
        face(goblin, golem);
        MoveWatch stabs = new MoveWatch(helper, new Script(helper), goblin, Goblin.Move.STABS, golem, START);
        helper.succeedWhen(() -> {
            stabs.assertPlayedOut();
            helper.assertTrue(hurt(golem), "the stabs did no damage");
            MobEffectInstance bleeding = golem.getEffect(ModEffects.BLEEDING);
            helper.assertTrue(bleeding != null, "the stabs left no bleeding");
            helper.assertTrue(goblin.cooldown(Goblin.Move.STABS) > 0, "the stabs can be used again at once");
            helper.assertTrue(!goblin.startMove(Goblin.Move.STABS, golem), "the goblin stabbed again before its cooldown ran out");
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "goblin_melee", timeoutTicks = FLANK_TIMEOUT)
    public static void flankGetsBehindAndBackstabs(GameTestHelper helper) {
        Goblin goblin = goblin(helper, 4.5, 1.5);
        IronGolem golem = golem(helper, 4.5, 4.5);
        // The golem faces the goblin: behind it is the far side
        face(golem, goblin);
        face(goblin, golem);
        MoveWatch flank = new MoveWatch(helper, new Script(helper), goblin, Goblin.Move.FLANK, golem, START);
        helper.succeedWhen(() -> {
            flank.assertPlayedOut();
            helper.assertTrue(goblin.getZ() > golem.getZ() + .5, "the goblin did not get behind the golem (at z " + goblin.getZ() + ", the golem at "
                    + golem.getZ() + ")");
            helper.assertTrue(hurt(golem), "the backstab missed");
            helper.assertTrue(golem.hasEffect(ModEffects.BLEEDING), "the backstab left no bleeding");
        });
    }

    /** Leaps away from what is too close, diagonally across the platform for room. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "goblin_evade", timeoutTicks = EVADE_TIMEOUT)
    public static void evadeLeapsFarBack(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Goblin goblin = goblin(helper, 3.5, 3.5);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(1.5, 2, 1.5));
        face(goblin, pig);
        Vec3[] start = new Vec3[1];
        Script script = new Script(helper);
        script.at(START, () -> start[0] = goblin.position());
        MoveWatch evade = new MoveWatch(helper, script, goblin, Goblin.Move.EVADE, pig, START);
        helper.succeedWhen(() -> {
            evade.assertPlayedOut();
            Vec3 moved = goblin.position().subtract(start[0]);
            double distance = Math.sqrt(moved.x * moved.x + moved.z * moved.z);
            helper.assertTrue(distance >= 4, "the evade leapt only " + distance + " blocks");
            helper.assertTrue(goblin.distanceTo(pig) >= start[0].distanceTo(pig.position()) + 3.5, "the evade did not leap away from the pig");
            helper.assertTrue(!hurt(pig), "the evade hurt the pig");
        });
    }

    // ---------------------------------------------------------------- knives

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "goblin_throw", timeoutTicks = THROW_TIMEOUT)
    public static void throwHitsEightBlocksAway(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Goblin goblin = goblin(helper, 4.5, .5);
        IronGolem golem = golem(helper, 4.5, 8.5);
        face(goblin, golem);
        MoveWatch thrown = new MoveWatch(helper, new Script(helper), goblin, Goblin.Move.THROW, golem, START);
        helper.succeedWhen(() -> {
            thrown.assertPlayedOut();
            helper.assertTrue(hurt(golem), "the knife missed the golem 8 blocks away");
            helper.assertTrue(golem.hasEffect(ModEffects.BLEEDING), "the knife left no bleeding");
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "goblin_fan", timeoutTicks = FAN_TIMEOUT)
    public static void fanHitsAcrossItsArc(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Goblin goblin = goblin(helper, 4.5, .5);
        IronGolem middle = golem(helper, 4.5, 5);
        // 30 degrees either side: the outer knives
        IronGolem left = golem(helper, 7.4, 5.5);
        IronGolem right = golem(helper, 1.6, 5.5);
        face(goblin, middle);
        MoveWatch fan = new MoveWatch(helper, new Script(helper), goblin, Goblin.Move.FAN, middle, START);
        helper.succeedWhen(() -> {
            fan.assertPlayedOut();
            helper.assertTrue(hurt(middle), "no knife went straight at the golem");
            helper.assertTrue(hurt(left) || hurt(right), "the knives did not fan out across the arc");
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "goblin_pin", timeoutTicks = PIN_TIMEOUT)
    public static void pinPinsTheVictim(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Goblin goblin = goblin(helper, 4.5, .5);
        IronGolem golem = golem(helper, 4.5, 6.5);
        face(goblin, golem);
        MoveWatch pin = new MoveWatch(helper, new Script(helper), goblin, Goblin.Move.PIN, golem, START);
        helper.succeedWhen(() -> {
            pin.assertPlayedOut();
            helper.assertTrue(golem.hasEffect(ModEffects.PINNED), "the golem was not pinned");
            helper.assertTrue(golem.getAttributeValue(Attributes.MOVEMENT_SPEED) <= 0, "the pinned golem can still walk");
        });
    }

    /** One goblin throws, then fans, through two others (one in the line of the throw, one in the fan): neither is touched. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "goblin_allies", timeoutTicks = 170)
    public static void knivesFlyThroughOtherGoblins(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Goblin thrower = goblin(helper, 4.5, .5);
        IronGolem golem = golem(helper, 4.5, 7.0);
        // In the line of the throw, and in the path of a knife 15 degrees to the side
        Goblin inLine = goblin(helper, 4.5, 3.0);
        Goblin aside = goblin(helper, 5.3, 3.4);
        face(thrower, golem);
        Script script = new Script(helper);
        MoveWatch thrown = new MoveWatch(helper, script, thrower, Goblin.Move.THROW, golem, START);
        MoveWatch fan = new MoveWatch(helper, script, thrower, Goblin.Move.FAN, golem, START + timing(Goblin.Move.THROW).total() + 20);
        script.watch(() -> {
            if (hurt(inLine) || hurt(aside)) {
                helper.fail("a goblin's knife hurt another goblin (in line: " + inLine.getHealth() + ", aside: " + aside.getHealth() + ")");
            }
        });
        helper.succeedWhen(() -> {
            thrown.assertPlayedOut();
            fan.assertPlayedOut();
            helper.assertTrue(hurt(golem), "no knife went through the goblins to the golem");
        });
    }

    /** A blow during the long wind-up of the fan breaks it off: no knife leaves, and the goblin must wait to try again. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "goblin_interrupt", timeoutTicks = 90)
    public static void blowDuringTheFansWindUpBreaksItOff(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Goblin goblin = goblin(helper, 4.5, .5);
        IronGolem golem = golem(helper, 4.5, 5.5);
        face(goblin, golem);
        int hitAfter = timing(Goblin.Move.FAN).prepare() / 2;
        Script script = new Script(helper);
        MoveWatch fan = new MoveWatch(helper, script, goblin, Goblin.Move.FAN, golem, START);
        int[] cooldown = {-1};
        script.at(START + hitAfter, () -> {
            helper.assertTrue(goblin.getPhase() == Goblin.Phase.PREPARE, "the fan's wind-up was over after " + hitAfter + " ticks");
            goblin.hurt(helper.getLevel().damageSources().mobAttack(golem), 2);
        });
        script.at(START + hitAfter + SLACK + 1, () -> cooldown[0] = goblin.cooldown(Goblin.Move.FAN));
        helper.succeedWhen(() -> {
            helper.assertTrue(fan.began(Goblin.Phase.NONE) >= 0, "the broken-off fan never went back to rest: " + fan.history());
            helper.assertTrue(fan.began(Goblin.Phase.EXECUTE) < 0, "the fan was thrown though the goblin was hit in its wind-up: " + fan.history());
            int recover = fan.began(Goblin.Phase.RECOVER);
            helper.assertTrue(recover >= hitAfter && recover <= hitAfter + SLACK, "the blow did not break the wind-up off at once: " + fan.history());
            helper.assertTrue(cooldown[0] > 0, "the goblin may try the fan again at once after it was broken off");
            helper.assertTrue(!hurt(golem), "a knife flew though the fan was broken off");
        });
    }

    // ---------------------------------------------------------------- on its own

    /** With a foe and its own mind, a goblin attacks by itself, and with more than one move. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "goblin_free", timeoutTicks = 600)
    public static void goblinFightsOnItsOwnWithSeveralMoves(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        IronGolem golem = golem(helper, 6.5, 6.5);
        // Kept alive however long the fight lasts
        AttributeInstance health = golem.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.setBaseValue(1000);
        }
        golem.setHealth(golem.getMaxHealth());
        Goblin goblin = helper.spawn(ModEntities.GOBLIN.get(), new Vec3(2.5, 2, 2.5));
        goblin.setTarget(golem);
        Set<Goblin.Move> used = EnumSet.noneOf(Goblin.Move.class);
        helper.onEachTick(() -> {
            if (goblin.getMove() != Goblin.Move.NONE) {
                used.add(goblin.getMove());
            }
            if (goblin.getTarget() == null && golem.isAlive()) {
                goblin.setTarget(golem);
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(goblin.isAlive(), "the goblin died");
            helper.assertTrue(used.size() >= 2 && hurt(golem), "left to itself the goblin used " + used + " and the golem has " + golem.getHealth()
                    + " health of " + golem.getMaxHealth());
        });
    }
}
