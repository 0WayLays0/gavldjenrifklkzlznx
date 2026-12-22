package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.umbra.UmbraScene;
import com.waylays.arcanes.registry.ModBlocks;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.umbra.BlackRiftSpell;
import com.waylays.arcanes.spells.umbra.ErasureSpell;
import com.waylays.arcanes.spells.umbra.TotalEclipseSpell;
import com.waylays.arcanes.spells.umbra.WorldInHandSpell;
import com.waylays.arcanes.umbra.FlaskBlockEntity;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import com.waylays.arcanes.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Server-side checks run by CI for Void Magic and its potions: five spells, all of the school; the rift draws foes in,
 * swallows shots, and brings its caster to it as it snaps shut; one erased is held, hurt, then let go, one it kills leaves
 * their shadow, one nearly dead does not get up; the ball shrinks who is in it, breaks where it is thrown and gives them
 * back their size; the tendrils crush, seize and lift who they run over; the eclipse's darkness, then its waves, strike
 * its foes; the Rootbound Flask hardens and heals, the Phylactery saves from death once and no more; both
 * stand as blocks. Pigs stand in for foes.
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
    public static void voidHasFiveSpells(GameTestHelper helper) {
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            if (SpellRegistry.getSpell(entry.getId()).getSchoolType() == ModSchools.UMBRA.get()) {
                count++;
            }
        }
        helper.assertTrue(count == 5, "expected 5 Void spells, found " + count);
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
        for (var flask : java.util.List.of(ModBlocks.ROOTBOUND_FLASK, ModBlocks.CHAINED_PHYLACTERY, ModBlocks.BLOODGLASS_BOTTLE, ModBlocks.NIGHTCUT_FLACON)) {
            BlockPos at = new BlockPos(x, 2, 4);
            x += 2;
            helper.setBlock(at, flask.get());
            helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(at)) instanceof FlaskBlockEntity, "a flask set down has nothing to draw it");
        }
        helper.succeed();
    }
}
