package com.waylays.arcanes.gametest;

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
import com.waylays.arcanes.spells.umbra.FalsePresenceSpell;
import com.waylays.arcanes.spells.umbra.ThousandFacesSpell;
import com.waylays.arcanes.spells.umbra.TotalEclipseSpell;
import com.waylays.arcanes.spells.umbra.WorldInHandSpell;
import com.waylays.arcanes.umbra.FlaskBlockEntity;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.List;

/**
 * Server-side checks run by CI for Void Magic and its potions: twelve spells, all of the school; the rift draws foes in,
 * swallows shots, and brings its caster to it as it snaps shut; one erased is held, hurt, then let go, one it kills leaves
 * their shadow, one nearly dead does not get up; the ball shrinks who is in it, breaks where it is thrown and gives them
 * back their size; the tendrils crush, seize and lift who they run over; the eclipse's darkness, then its waves, strike
 * its foes; the double does as its caster does, then as it sees fit, and changes places with them; presences fall on their
 * foe; the arms hold, then carry off; the forge gives a blade, or lays a wall and takes it up again; the fold moves its
 * caster and turns shots from them; the globe eats shots, keeps things and gives them back; the crowd scatters; the
 * Rootbound Flask hardens and heals, the Phylactery saves from death once and no more; both stand as blocks. Pigs stand in
 * for foes.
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
    public static void voidHasTwelveSpells(GameTestHelper helper) {
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            if (SpellRegistry.getSpell(entry.getId()).getSchoolType() == ModSchools.UMBRA.get()) {
                count++;
            }
        }
        helper.assertTrue(count == 12, "expected 12 Void spells, found " + count);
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

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_presence", timeoutTicks = 200)
    public static void presencesFallOnTheirFoe(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 4.5, 4.5);
        List<DarkDouble> all = FalsePresenceSpell.surround(helper.getLevel(), w, ModSpells.FALSE_PRESENCE.get(), 1, 1);
        helper.assertTrue(all.size() == FalsePresenceSpell.each(1), "expected " + FalsePresenceSpell.each(1) + " presences round the pig, got " + all.size());
        long real = all.stream().filter(DarkDouble::solid).count();
        helper.assertTrue(real > 0 && real < all.size(), "they are all real, or none is: " + real);
        helper.succeedWhen(() -> {
            helper.assertTrue(hurt(p), "no presence struck the pig");
            helper.assertTrue(!hurt(w), "a presence struck its own caster");
            GameTestSetup.clearLeftovers(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_grasp", timeoutTicks = 120)
    public static void armsHoldThenCarry(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        for (int x = 0; x < 9; x++) {
            for (int y = 2; y < 7; y++) {
                helper.setBlock(new BlockPos(x, y, 8), Blocks.STONE);
            }
        }
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 6.5, 3.5);
        ItemEntity item = helper.spawnItem(Items.DIAMOND, 5.5f, 2.2f, 3.5f);
        double ground = p.getY();
        ReflectScene s = ReflectScene.grasp(helper.getLevel(), w, ModSpells.VOID_GRASP.get(), 1, helper.absoluteVec(new Vec3(6.5, 2, 3.5)), 2.6f, 100, 1.5f);
        helper.runAtTickTime(22, () -> {
            helper.assertTrue(s.holding() == 2, "the arms should hold the pig and the diamond, they hold " + s.holding());
            helper.assertTrue(hurt(p) && p.getY() > ground + .3, "the arms did not seize the pig off the ground");
            helper.assertTrue(ReflectScene.graspOf(w) == s, "the caster has no arms out");
            s.carry(w);
        });
        helper.runAtTickTime(22 + ReflectScene.CARRY + 6, () -> {
            // Straight before the caster, at the foot of the wall
            Vec3 there = helper.absoluteVec(new Vec3(1.5, 2, 7.5));
            helper.assertTrue(p.isAlive() && p.position().distanceTo(there) < 3, "the pig was not carried where the caster looks: " + p.position().distanceTo(there));
            helper.assertTrue(item.isAlive() && item.position().distanceTo(there) < 3, "the diamond was not carried where the caster looks");
        });
        helper.runAtTickTime(22 + ReflectScene.CARRY + ReflectScene.BACK + 6, () -> {
            helper.assertTrue(s.isRemoved(), "the arms did not go back");
            helper.assertTrue(!hurt(w), "the arms hurt their own caster");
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

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_shift", timeoutTicks = 100)
    public static void foldMovesThenBringsBack(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        for (int x = 0; x < 9; x++) {
            for (int y = 2; y < 7; y++) {
                helper.setBlock(new BlockPos(x, y, 8), Blocks.STONE);
            }
        }
        Witch w = caster(helper, 4.5, 1.5);
        Vec3 start = w.position();
        ReflectScene s = ReflectScene.fold(helper.getLevel(), w, ModSpells.VOID_SHIFT.get(), 1, 20, 80);
        helper.assertTrue(s != null && w.getZ() > start.z + 4, "the distance was not folded away");
        Pig p = pig(helper, 1.5, 1.5);
        helper.runAtTickTime(10, () -> {
            Arrow shot = new Arrow(EntityType.ARROW, helper.getLevel());
            shot.setOwner(p);
            Vec3 heart = w.getBoundingBox().getCenter();
            shot.setPos(heart.subtract(0, 0, 4));
            shot.setDeltaMovement(0, 0, .8);
            helper.getLevel().addFreshEntity(shot);
        });
        helper.runAtTickTime(24, () -> {
            helper.assertTrue(!hurt(w), "an arrow shot at the caster was not led astray");
            helper.assertTrue(ReflectScene.foldOf(w) == s, "the fold is not open");
            s.goBack(w);
            helper.assertTrue(w.position().distanceTo(start) < .6, "the caster is not back where they were");
        });
        helper.runAtTickTime(24 + ReflectScene.SHUT + 6, () -> {
            helper.assertTrue(s.isRemoved(), "the fold did not shut");
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_oblivion", timeoutTicks = 140)
    public static void globeEatsShotsAndKeepsThings(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 6.5, 5.5);
        ItemEntity item = helper.spawnItem(Items.DIAMOND, 5.5f, 2.2f, 5.5f);
        ReflectScene s = ReflectScene.oblivion(helper.getLevel(), w, ModSpells.OBLIVION.get(), 1, helper.absoluteVec(new Vec3(5.5, 2.6, 5.5)), 2.4f, 60);
        Arrow[] shot = new Arrow[1];
        helper.runAtTickTime(ReflectScene.OPENING + 6, () -> {
            helper.assertTrue(item.isRemoved() && s.keeps() == 1, "the diamond is not gone");
            helper.assertTrue(p.hasEffect(ModEffects.SILENCE), "the pig is not silenced");
            shot[0] = new Arrow(EntityType.ARROW, helper.getLevel());
            shot[0].setOwner(p);
            shot[0].setPos(helper.absoluteVec(new Vec3(5.5, 3.6, 5.5)));
            helper.getLevel().addFreshEntity(shot[0]);
        });
        helper.runAtTickTime(ReflectScene.OPENING + 12, () -> helper.assertTrue(shot[0].isRemoved() && s.taken() > 0, "the globe did not take the arrow in"));
        helper.runAtTickTime(60 + ReflectScene.CLOSING + 8, () -> {
            helper.assertTrue(s.isRemoved(), "the globe did not close");
            helper.assertItemEntityPresent(Items.DIAMOND, new BlockPos(5, 2, 5), 3);
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_faces", timeoutTicks = 80)
    public static void crowdScattersAndTrades(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        List<DarkDouble> all = ThousandFacesSpell.scatter(helper.getLevel(), w, ModSpells.THOUSAND_FACES.get(), 1, 2);
        helper.assertTrue(all.size() == ThousandFacesSpell.faces(1), "expected " + ThousandFacesSpell.faces(1) + " faces, got " + all.size());
        helper.runAtTickTime(16, () -> {
            long out = all.stream().filter(d -> d.isAlive() && d.position().distanceTo(w.position()) > 1.5).count();
            helper.assertTrue(out >= all.size() / 2, "the crowd did not scatter: " + out);
            DarkDouble to = all.getFirst();
            Vec3 its = to.position();
            to.trade(w);
            helper.assertTrue(w.position().distanceTo(its) < .5, "the caster did not take the place of one of them");
            all.forEach(DarkDouble::fade);
        });
        helper.runAtTickTime(16 + DarkDouble.GOING + 6, () -> {
            helper.assertTrue(all.stream().allMatch(DarkDouble::isRemoved), "some of the crowd are still there");
            helper.assertTrue(!hurt(w), "the crowd hurt its own caster");
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_rootbound", timeoutTicks = 80)
    public static void rootboundHardensAndHeals(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Pig p = pig(helper, 4.5, 4.5);
        double armor = p.getAttributeValue(Attributes.ARMOR);
        p.setHealth(4);
        p.addEffect(new MobEffectInstance(ModEffects.ROOTBOUND, 200));
        helper.assertTrue(p.getAttributeValue(Attributes.ARMOR) >= armor + 8, "the roots do not harden the pig");
        helper.runAtTickTime(50, () -> {
            helper.assertTrue(p.getHealth() >= 6, "the roots did not heal the pig: " + p.getHealth());
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_phylactery", timeoutTicks = 80)
    public static void phylacterySavesOnce(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Pig p = pig(helper, 4.5, 4.5);
        p.addEffect(new MobEffectInstance(ModEffects.CHAINED_SOUL, 400));
        p.hurt(helper.getLevel().damageSources().generic(), 1000);
        helper.assertTrue(p.isAlive() && p.getHealth() > 1, "the chain did not hold the pig back from death");
        helper.assertTrue(!p.hasEffect(ModEffects.CHAINED_SOUL), "the chain did not break");
        p.removeAllEffects();
        p.invulnerableTime = 0;
        p.hurt(helper.getLevel().damageSources().generic(), 1000);
        helper.assertTrue(!p.isAlive(), "the chain held twice");
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_simple_flasks")
    public static void simpleFlasksHealAndHide(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Pig p = pig(helper, 4.5, 4.5);
        p.setHealth(1);
        ItemStack red = new ItemStack(ModItems.BLOODGLASS_BOTTLE.get()), black = new ItemStack(ModItems.NIGHTCUT_FLACON.get());
        red.getItem().finishUsingItem(red, helper.getLevel(), p);
        helper.assertTrue(p.getHealth() >= Math.min(p.getMaxHealth(), 11) && p.hasEffect(MobEffects.DAMAGE_BOOST), "the Bloodglass Bottle did not heal: " + p.getHealth());
        black.getItem().finishUsingItem(black, helper.getLevel(), p);
        helper.assertTrue(p.hasEffect(MobEffects.INVISIBILITY) && p.hasEffect(MobEffects.MOVEMENT_SPEED), "the Nightcut Flacon did not hide the pig");
        helper.assertTrue(red.isEmpty() && black.isEmpty(), "a flask drunk is still full");
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void flasksStandAsBlocks(GameTestHelper helper) {
        int x = 1;
        for (var flask : List.of(ModBlocks.ROOTBOUND_FLASK, ModBlocks.CHAINED_PHYLACTERY, ModBlocks.BLOODGLASS_BOTTLE, ModBlocks.NIGHTCUT_FLACON)) {
            BlockPos at = new BlockPos(x, 2, 4);
            x += 2;
            helper.setBlock(at, flask.get());
            helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(at)) instanceof FlaskBlockEntity, "a flask set down has nothing to draw it");
        }
        helper.succeed();
    }
}
