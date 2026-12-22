package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.umbra.UmbraScene;
import com.waylays.arcanes.registry.ModBlocks;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.umbra.ErasureSpell;
import com.waylays.arcanes.spells.umbra.TotalEclipseSpell;
import com.waylays.arcanes.spells.umbra.UmbralAscensionSpell;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Server-side checks run by CI for Void Magic and its two potions: five spells, all of the school; the void's body is
 * put on and left; one erased is held, hurt, then let go, and one it kills leaves their shadow; the bubble shrinks who is
 * in it, bursts where it is thrown and gives them back their size; the river burns who it runs over; the black sun marks
 * its foe, then strikes; the Rootbound Flask hardens and heals, the Phylactery saves from death once and no more; both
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

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_ascension", timeoutTicks = 80)
    public static void ascensionIsPutOnAndLeft(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        UmbralAscensionSpell spell = (UmbralAscensionSpell) ModSpells.UMBRAL_ASCENSION.get();
        helper.assertTrue(spell.toggle(helper.getLevel(), 1, w) != null, "the void's body was not put on");
        helper.runAtTickTime(12, () -> {
            helper.assertTrue(w.hasEffect(ModEffects.UMBRAL_FORM), "the caster has not the void's body");
            helper.assertTrue(spell.toggle(helper.getLevel(), 1, w) == null, "a second cast did not leave the void's body");
        });
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(!w.hasEffect(ModEffects.UMBRAL_FORM), "the caster still has the void's body");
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

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_orb", timeoutTicks = 100)
    public static void bubbleShrinksThenBursts(GameTestHelper helper) {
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
            helper.assertTrue(UmbraScene.orbOf(w) == s, "the caster holds no bubble");
            s.hurl(w);
        });
        helper.runAtTickTime(70, () -> {
            helper.assertTrue(s.isRemoved(), "the bubble did not burst");
            helper.assertTrue(hurt(p), "the burst did not hurt the pig");
            helper.assertTrue(!p.isAlive() || Math.abs(p.getBbHeight() - tall) < .01f, "the pig did not get its size back: " + p.getBbHeight());
            helper.assertTrue(!p.isPassenger(), "the pig is still in the bubble");
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_river", timeoutTicks = 80)
    public static void riverBurnsWhoItRunsOver(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        Pig p = pig(helper, 4.5, 6.5);
        helper.onEachTick(() -> {
            if (!hurt(p)) {
                UmbraScene.holdRiver(helper.getLevel(), w, ModSpells.RIVER_OF_STARS.get(), 1, 1);
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(hurt(p), "the river did not hurt the pig before it");
            GameTestSetup.clearLeftovers(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "umbra_eclipse", timeoutTicks = 100)
    public static void blackSunMarksThenStrikes(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 6.5, 6.5);
        UmbraScene s = TotalEclipseSpell.darken(helper.getLevel(), w, ModSpells.TOTAL_ECLIPSE.get(), 1, 4);
        helper.runAtTickTime(UmbraScene.NIGHTFALL - 5, () -> {
            helper.assertTrue(java.util.Arrays.stream(s.struck()).anyMatch(id -> id == p.getId()), "the black sun did not mark the pig");
            helper.assertTrue(!hurt(p), "the pig was hurt before the lance fell");
            helper.assertTrue(p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the night does not slow the pig");
        });
        helper.runAtTickTime(UmbraScene.NIGHTFALL + 8, () -> {
            helper.assertTrue(hurt(p), "the lance did not strike the pig");
            helper.assertTrue(!hurt(w), "the lance struck its own caster");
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
