package com.waylays.arcanes.gametest;

import com.waylays.arcanes.entity.umbra.HollowScene;
import net.minecraft.world.entity.animal.IronGolem;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.umbra.DarkDouble;
import com.waylays.arcanes.entity.umbra.ForgeForm;
import com.waylays.arcanes.entity.umbra.ReflectScene;
import com.waylays.arcanes.entity.umbra.UmbraScene;
import com.waylays.arcanes.registry.ModBlocks;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModItems;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.umbra.BlackDoppelgangerSpell;
import com.waylays.arcanes.spells.umbra.BlackRiftSpell;
import com.waylays.arcanes.spells.umbra.ErasureSpell;
import com.waylays.arcanes.spells.umbra.TotalEclipseSpell;
import com.waylays.arcanes.spells.umbra.WorldInHandSpell;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;


/**
 * Server-side checks run by CI for Void Magic: fourteen spells, all of the school; the rift draws foes in,
 * swallows shots, and brings its caster to it as it snaps shut; one erased is held, hurt, then let go, one it kills leaves
 * their shadow, one nearly dead does not get up; the ball shrinks who is in it, breaks where it is thrown and gives them
 * back their size; the tendrils crush, seize and lift who they run over; the eclipse's darkness, then its waves, strike
 * its foes; the double does as its caster does, then as it sees fit, and changes places with them;
 * the forge gives a blade, or lays a wall and takes it up again; one who is hollow is not touched by shots, and erases those
 * before them; the halo strikes, is thrown, comes home; the cut goes through walls; the slab silences, then topples; the
 * needles pin; one who is nowhere cannot be struck, and throws others off as they come back; the disc swallows, then gives
 * back. Pigs stand
 * in for foes.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class UmbraGameTests {
    private UmbraGameTests() {}

    private static Witch caster(GameTestHelper helper, double x, double z) {
        Witch w = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(x, 2, z));
        w.setYRot(0);
        w.setYHeadRot(0);
        w.setXRot(0);
        return w;
    }

    private static Pig pig(GameTestHelper helper, double x, double z) {
        return helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(x, 2, z));
    }

    private static boolean hurt(LivingEntity e) {
        return !e.isAlive() || e.getHealth() < e.getMaxHealth();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void voidHasFourteenSpells(GameTestHelper helper) {
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            if (SpellRegistry.getSpell(entry.getId()).getSchoolType() == ModSchools.UMBRA.get()) {
                count++;
            }
        }
        helper.assertTrue(count == 14, "expected 14 Void spells, found " + count);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_rift", timeoutTicks = 100)
    public static void riftDrawsInThenSnapsShut(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 7.5, 7.5);
        Vec3 middle = helper.absoluteVec(new Vec3(4.5, 2, 4.5));
        double far = p.position().distanceTo(middle);
        UmbraScene s = BlackRiftSpell.tear(helper.getLevel(), w, ModSpells.BLACK_RIFT.get(), 1, middle, 4);
        Arrow[] shot = new Arrow[1];
        helper.runAtTickTime(12, () -> {
            shot[0] = new Arrow(EntityType.ARROW, helper.getLevel());
            shot[0].setOwner(p);
            shot[0].setPos(middle.add(0, 2, 1.5));
            helper.getLevel().addFreshEntity(shot[0]);
        });
        helper.runAtTickTime(24, () -> {
            helper.assertTrue(shot[0].isRemoved(), "the rift did not swallow the arrow");
            helper.assertTrue(!p.isAlive() || p.position().distanceTo(middle) < far - .5, "the rift did not draw the pig in");
            helper.assertTrue(UmbraScene.riftOf(w) == s, "the caster has no rift open");
            s.stepThrough(w);
            helper.assertTrue(w.position().distanceTo(middle) < 1.5, "the caster did not step out of the rift");
        });
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(s.isRemoved(), "the rift did not shut");
            helper.assertTrue(hurt(p), "the rift did not hurt the pig as it shut");
            helper.assertTrue(!hurt(w), "the rift hurt its own caster");
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_erasure", timeoutTicks = 160)
    public static void erasedThenGivenBack(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 6.5, 6.5);
        ErasureSpell.erase(helper.getLevel(), w, ModSpells.ERASURE.get(), 1, p, 2);
        helper.runAtTickTime(20, () -> helper.assertTrue(p.hasEffect(ModEffects.VOID_HELD), "the shadow is not held on the ground"));
        helper.runAtTickTime(ErasureSpell.hold(1) + UmbraScene.RISING + 25, () -> {
            helper.assertTrue(p.isAlive(), "the pig did not come back");
            helper.assertTrue(hurt(p), "being erased did not hurt the pig");
            helper.assertTrue(!p.hasEffect(ModEffects.VOID_HELD), "the pig is still held");
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_erasure_last", timeoutTicks = 80)
    public static void oneItKillsLeavesTheirShadow(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 6.5, 6.5);
        UmbraScene s = ErasureSpell.erase(helper.getLevel(), w, ModSpells.ERASURE.get(), 1, p, 200);
        helper.runAtTickTime(50, () -> {
            helper.assertTrue(!p.isAlive(), "the pig survived");
            helper.assertTrue(!s.isRemoved() && s.state() == 2, "no shadow is left on the ground");
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_erasure_good", timeoutTicks = 60)
    public static void nearlyDeadDoNotGetUp(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 6.5, 6.5);
        p.setHealth(p.getMaxHealth() * .15f);
        // A blow far too light to kill it by itself
        ErasureSpell.erase(helper.getLevel(), w, ModSpells.ERASURE.get(), 1, p, .1f);
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(!p.isAlive(), "the pig, nearly dead, was spared");
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_orb", timeoutTicks = 100)
    public static void ballShrinksThenBreaks(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        for (int x = 0; x < 9; x++) {
            for (int y = 2; y < 7; y++) {
                helper.setBlock(new BlockPos(x, y, 8), Blocks.STONE);
            }
        }
        Witch w = caster(helper, 4.5, 1.5);
        Pig p = pig(helper, 4.5, 5.5);
        float tall = p.getBbHeight();
        UmbraScene s = WorldInHandSpell.hold(helper.getLevel(), w, ModSpells.WORLD_IN_HAND.get(), 1, p, 3);
        helper.runAtTickTime(25, () -> {
            helper.assertTrue(p.getBbHeight() < tall * .7f, "the pig was not shrunk: " + p.getBbHeight());
            helper.assertTrue(UmbraScene.orbOf(w) == s, "the caster holds no ball");
            s.hurl(w);
        });
        helper.runAtTickTime(70, () -> {
            helper.assertTrue(s.isRemoved(), "the ball did not break");
            helper.assertTrue(hurt(p), "its breaking did not hurt the pig");
            helper.assertTrue(!p.isAlive() || Math.abs(p.getBbHeight() - tall) < .01f, "the pig did not get its size back: " + p.getBbHeight());
            helper.assertTrue(!p.isPassenger(), "the pig is still in the ball");
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_tendrils", timeoutTicks = 100)
    public static void tendrilsCrushSeizeAndLift(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        Pig p = pig(helper, 4.5, 6.5);
        double ground = p.getY();
        boolean[] lifted = {false};
        helper.onEachTick(() -> {
            if (!lifted[0]) {
                UmbraScene.holdTendrils(helper.getLevel(), w, ModSpells.DEVOURING_TENDRILS.get(), 1, .5f);
                lifted[0] = p.getY() > ground + .4 && hurt(p);
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(hurt(p), "the tendrils did not hurt the pig before them");
            helper.assertTrue(lifted[0], "the tendrils did not lift the pig");
            helper.assertTrue(!hurt(w), "the tendrils hurt their own caster");
            GameTestSetup.clearLeftovers(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_eclipse", timeoutTicks = 160)
    public static void darknessRollsOverFoes(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 6.5, 6.5);
        TotalEclipseSpell.darken(helper.getLevel(), w, ModSpells.TOTAL_ECLIPSE.get(), 1, 4);
        float[] left = new float[1];
        helper.runAtTickTime(UmbraScene.NIGHTFALL + 4, () -> {
            helper.assertTrue(hurt(p) && p.isAlive(), "the darkness did not strike the pig as it rolled over it: " + p.getHealth());
            helper.assertTrue(p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the darkness does not slow the pig");
            left[0] = p.getHealth();
        });
        helper.runAtTickTime(UmbraScene.NIGHTFALL + UmbraScene.FIRST_WAVE + UmbraScene.WAVE_RUN + 4, () -> {
            helper.assertTrue(!p.isAlive() || p.getHealth() < left[0], "the first wave did not strike the pig");
            helper.assertTrue(!hurt(w), "the waves struck their own caster");
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_double", timeoutTicks = 100)
    public static void doubleMirrorsThenTrades(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 5.5, 1.5);
        // As tall as the double's look is high
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(3.8, 2, 4.4));
        DarkDouble d = BlackDoppelgangerSpell.stepOut(helper.getLevel(), w, ModSpells.BLACK_DOPPELGANGER.get(), 1, 2);
        double[] from = new double[1];
        helper.runAtTickTime(12, () -> {
            helper.assertTrue(d.position().distanceTo(w.position()) > 1.2, "the double did not step out of its caster");
            from[0] = d.getZ();
        });
        for (int t = 13; t < 18; t++) {
            helper.runAtTickTime(t, () -> w.setPos(w.position().add(0, 0, .15)));
        }
        helper.runAtTickTime(24, () -> {
            helper.assertTrue(d.getZ() > from[0] + .4, "the double does not walk as its caster walks");
            w.swing(InteractionHand.MAIN_HAND);
        });
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(hurt(cow) && d.struck() == 1, "the double did not strike as its caster struck");
            d.setFree();
            helper.assertTrue(d.free(), "the double was not set free");
            Vec3 its = d.position(), theirs = w.position();
            d.trade(w);
            helper.assertTrue(w.position().distanceTo(its) < .5 && d.position().distanceTo(theirs) < .5, "the caster and the double did not change places");
            d.fade();
        });
        helper.runAtTickTime(30 + DarkDouble.GOING + 5, () -> {
            helper.assertTrue(d.isRemoved(), "the double did not come apart");
            helper.assertTrue(!hurt(w), "the double hurt its own caster");
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_forge", timeoutTicks = 80)
    public static void forgeGivesABlade(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        ReflectScene s = ReflectScene.forge(helper.getLevel(), w, ModSpells.ABYSSAL_FORGE.get(), 1, 12, 200);
        helper.assertTrue(ReflectScene.forgeOf(w) == s, "no mass waits before the caster");
        s.shape(ForgeForm.BLADE);
        helper.runAtTickTime(ReflectScene.FORMING + 6, () -> {
            helper.assertTrue(w.getMainHandItem().is(ModItems.ABYSSAL_BLADE.get()), "the caster holds no blade");
            helper.assertTrue(w.getAttributeValue(Attributes.ATTACK_DAMAGE) >= 11, "the blade is blunt: " + w.getAttributeValue(Attributes.ATTACK_DAMAGE));
        });
        helper.runAtTickTime(ReflectScene.FORMING + ReflectScene.FORGE_GONE + 8, () -> {
            helper.assertTrue(s.isRemoved(), "the mass is still there");
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_forge_wall", timeoutTicks = 160)
    public static void forgeLaysAWallThenTakesItUp(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        BlockPos middle = new BlockPos(4, 3, 4);
        ReflectScene s = ReflectScene.forge(helper.getLevel(), w, ModSpells.ABYSSAL_FORGE.get(), 1, 12, 60);
        s.shape(ForgeForm.WALL);
        helper.runAtTickTime(ReflectScene.FORMING + 16, () -> {
            helper.assertTrue(s.laid() == 15, "expected a wall of 15 blocks, got " + s.laid());
            helper.assertBlockPresent(ModBlocks.VOID_MATTER.get(), middle);
        });
        helper.runAtTickTime(ReflectScene.FORMING + 60 + 16, () -> {
            helper.assertTrue(s.isRemoved(), "the wall outlasts its time");
            helper.assertBlockPresent(Blocks.AIR, middle);
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    /** One as tall as those it stands for, that lives through what is done to it. */
    private static IronGolem golem(GameTestHelper helper, double x, double z) {
        return helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new Vec3(x, 2, z));
    }

    private static Arrow shotAt(GameTestHelper helper, LivingEntity by, Vec3 from, Vec3 way) {
        Arrow shot = new Arrow(EntityType.ARROW, helper.getLevel());
        shot.setOwner(by);
        shot.setPos(from);
        shot.setDeltaMovement(way);
        helper.getLevel().addFreshEntity(shot);
        return shot;
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_incarnate", timeoutTicks = 120)
    public static void hollowTheyAreUntouchedAndErase(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        Pig p = pig(helper, 4.5, 5.5);
        HollowScene s = HollowScene.incarnate(helper.getLevel(), w, ModSpells.VOID_INCARNATE.get(), 1, 4, 60);
        Arrow[] shot = new Arrow[1];
        helper.runAtTickTime(16, () -> {
            helper.assertTrue(HollowScene.on(w, HollowScene.Kind.INCARNATE) == s, "the caster is not hollow");
            shot[0] = shotAt(helper, p, w.getEyePosition().add(0, 0, 1.6), new Vec3(0, 0, -.6));
        });
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(shot[0].isRemoved(), "the arrow is still there");
            helper.assertTrue(!hurt(w), "an arrow struck someone who is not there");
            helper.assertTrue(s.gesture(w) == 1, "the hand raised took no one");
        });
        helper.runAtTickTime(34, () -> helper.assertTrue(hurt(p), "the gesture did not erase the pig"));
        helper.runAtTickTime(60 + HollowScene.LEAVING + 6, () -> {
            helper.assertTrue(s.isRemoved(), "they are hollow for ever");
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_halo", timeoutTicks = 140)
    public static void haloStrikesThenIsThrown(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        IronGolem g = golem(helper, 4.5, 6);
        HollowScene s = HollowScene.crown(helper.getLevel(), w, ModSpells.BLACK_HALO.get(), 1, 100, 10);
        float[] left = new float[1];
        helper.runAtTickTime(44, () -> {
            helper.assertTrue(hurt(g), "no ray of the halo struck the golem");
            left[0] = g.getHealth();
            helper.assertTrue(s.hurl(w) && s.state() == 2, "the halo was not thrown");
        });
        helper.runAtTickTime(44 + HollowScene.THROW * 2 + 4, () -> {
            helper.assertTrue(left[0] - g.getHealth() > 12, "the halo thrown did not cut the golem twice: " + (left[0] - g.getHealth()));
            helper.assertTrue(s.state() == 0, "the halo did not come home");
            helper.assertTrue(!hurt(w), "the halo struck its own caster");
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_cut", timeoutTicks = 80)
    public static void cutGoesThroughWalls(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        for (int x = 0; x < 9; x++) {
            for (int y = 2; y < 7; y++) {
                helper.setBlock(new BlockPos(x, y, 4), Blocks.STONE);
            }
        }
        Witch w = caster(helper, 4.5, 1.5);
        IronGolem g = golem(helper, 4.5, 6.5);
        HollowScene first = HollowScene.cut(helper.getLevel(), w, ModSpells.SEVERANCE.get(), 1, 0, 16, 6);
        float[] left = new float[1];
        helper.runAtTickTime(HollowScene.FALLS + 4, () -> {
            helper.assertTrue(hurt(g), "the cut stopped at the wall");
            helper.assertTrue(HollowScene.lastCut(w) == first && first.state() == 0, "the first cut is not known");
            left[0] = g.getHealth();
            HollowScene.cut(helper.getLevel(), w, ModSpells.SEVERANCE.get(), 1, 2, 16, 6);
        });
        helper.runAtTickTime(HollowScene.FALLS * 2 + 10, () -> {
            helper.assertTrue(g.getHealth() < left[0], "the last cut did nothing");
            helper.assertTrue(!hurt(w), "the cut went through its own caster");
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_monolith", timeoutTicks = 120)
    public static void slabSilencesThenTopples(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig near = pig(helper, 5.5, 3.5);
        Cow far = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(4.5, 2, 8.2));
        HollowScene s = HollowScene.raise(helper.getLevel(), w, ModSpells.MONOLITH.get(), 1, helper.absoluteVec(new Vec3(4.5, 2, 2.5)), 100, 2);
        helper.runAtTickTime(HollowScene.FALL + 3, () -> helper.assertTrue(hurt(near), "the slab came down on no one"));
        helper.runAtTickTime(HollowScene.FALL + 10, () -> {
            helper.assertTrue(far.hasEffect(ModEffects.SILENCE), "spells can be cast near the slab");
            helper.assertTrue(!hurt(far), "the slab struck too far");
            helper.assertTrue(HollowScene.standing(w) == s, "the slab does not stand");
            s.topple(new Vec3(0, 0, 1));
        });
        helper.runAtTickTime(HollowScene.FALL + 10 + HollowScene.TOPPLE + 4, () -> helper.assertTrue(hurt(far), "the slab toppled on no one"));
        helper.runAtTickTime(HollowScene.FALL + 10 + HollowScene.TOPPLE + HollowScene.GONE + 8, () -> {
            helper.assertTrue(s.isRemoved(), "the slab is still there");
            helper.assertTrue(!hurt(w), "the slab struck its own caster");
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_rain", timeoutTicks = 120)
    public static void needlesFall(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        IronGolem g = golem(helper, 6, 6);
        HollowScene.rain(helper.getLevel(), w, ModSpells.BLACK_RAIN.get(), 1, g.position(), 1.6f, 20, 4);
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(hurt(g), "no needle struck the golem");
            helper.assertTrue(g.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the golem is not pinned");
            helper.assertTrue(!hurt(w), "a needle struck the caster");
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_nowhere", timeoutTicks = 80)
    public static void nowhereThenBack(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        Pig p = pig(helper, 6, 4.5);
        double speed = w.getAttributeValue(Attributes.MOVEMENT_SPEED);
        HollowScene s = HollowScene.leave(helper.getLevel(), w, ModSpells.NOWHERE.get(), 1, 60, 3);
        helper.runAtTickTime(10, () -> {
            helper.assertTrue(!w.hurt(helper.getLevel().damageSources().mobAttack(p), 5) && !hurt(w), "someone who is not there was struck");
            helper.assertTrue(w.getAttributeValue(Attributes.MOVEMENT_SPEED) > speed * 1.4, "they are no faster");
            s.takeBack(w);
        });
        helper.runAtTickTime(14, () -> {
            helper.assertTrue(s.isRemoved() && hurt(p), "the place taken back threw no one off");
            helper.assertTrue(Math.abs(w.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed) < 1.0E-4, "they are still as fast");
            helper.assertTrue(w.hurt(helper.getLevel().damageSources().mobAttack(p), 5), "they are back, and still cannot be struck");
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_disc", timeoutTicks = 80)
    public static void discSwallowsThenGivesBack(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        IronGolem g = golem(helper, 4.5, 7);
        HollowScene s = HollowScene.open(helper.getLevel(), w, ModSpells.SWALLOWED_LIGHT.get(), 1, 100, 6);
        Arrow[] shot = new Arrow[1];
        helper.runAtTickTime(6, () -> shot[0] = shotAt(helper, g, w.getEyePosition().add(0, 0, 3.4), new Vec3(0, 0, -.7)));
        helper.runAtTickTime(12, () -> {
            helper.assertTrue(shot[0].isRemoved() && s.swallowed() >= HollowScene.SHOT_WORTH, "the disc did not swallow the arrow");
            helper.assertTrue(!hurt(w), "the arrow went through the disc");
            float before = s.swallowed();
            w.hurt(helper.getLevel().damageSources().mobAttack(g), 10);
            helper.assertTrue(s.swallowed() > before + 7 && w.getMaxHealth() - w.getHealth() < 4, "the disc did not take the blow: " + (w.getMaxHealth() - w.getHealth()));
            s.giveBack(w);
        });
        helper.runAtTickTime(18, () -> {
            helper.assertTrue(s.isRemoved(), "the disc is still open");
            helper.assertTrue(hurt(g), "nothing was given back to the golem");
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }
}
