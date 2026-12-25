package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.frost.FrostScene;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.registry.ModSpells;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.List;

import static com.waylays.arcanes.gametest.NightmareGameTests.caster;
import static com.waylays.arcanes.gametest.NightmareGameTests.done;
import static com.waylays.arcanes.gametest.NightmareGameTests.golem;
import static com.waylays.arcanes.gametest.NightmareGameTests.hurt;

/** The White Silence: its steps of cold and its nine spells. */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class FrostGameTests {
    private FrostGameTests() {}

    /** What {@code amount} of a mob's own blow takes from {@code e}. */
    private static float struck(LivingEntity by, LivingEntity e, float amount) {
        float before = e.getHealth();
        e.invulnerableTime = 0;
        e.hurt(e.level().damageSources().mobAttack(by), amount);
        return before - e.getHealth();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void iceMagicHasNineSpells(GameTestHelper helper) {
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            if (SpellRegistry.getSpell(entry.getId()).getSchoolType() == ModSchools.FROST.get()) {
                count++;
            }
        }
        helper.assertTrue(count == 9, "expected 9 spells of the White Silence, found " + count);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "frost_cold", timeoutTicks = 60)
    public static void coldGoesByStepsAndBreaksUnderArms(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        IronGolem g = golem(helper, 4.5, 6);
        double speed = g.getAttributeValue(Attributes.MOVEMENT_SPEED);
        float plain = struck(w, g, 10);
        FrostScene.chill(g, 1, w);
        helper.assertTrue(FrostScene.cold(g) == 1 && g.getAttributeValue(Attributes.MOVEMENT_SPEED) < speed * .92, "chilled, it is no slower");
        FrostScene.chill(g, 5, w);
        helper.assertTrue(FrostScene.cold(g) == 3 && Math.abs(g.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed) < 1.0E-4, "brittle, it should not be slowed (" + FrostScene.cold(g) + ")");
        float brittle = struck(w, g, 10);
        helper.assertTrue(brittle > plain * 1.2f && FrostScene.cold(g) == 0, "a blow of arms took " + brittle + " of a brittle golem, " + plain + " of a whole one; cold left: " + FrostScene.cold(g));
        done(helper);
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "frost_debt", timeoutTicks = 160)
    public static void heatDebtDrawsThenShocks(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        IronGolem g = golem(helper, 4.5, 6);
        FrostScene s = FrostScene.draw(w, ModSpells.HEAT_DEBT.get(), 8);
        helper.assertTrue(s != null, "no one to draw from");
        helper.runAfterDelay(FrostScene.EMBER_DRAWS + 6, () -> {
            helper.assertTrue(s.state() == 1 && s.count() >= 80 && hurt(g), "nothing was drawn (" + s.count() + ", state " + s.state() + ")");
            FrostScene.chill(g, 2, w);
            float before = g.getHealth();
            g.invulnerableTime = 0;
            s.give(w);
            helper.assertTrue(before - g.getHealth() > 6 && FrostScene.cold(g) == 0, "the shock took " + (before - g.getHealth()) + ", cold left: " + FrostScene.cold(g));
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "frost_seed", timeoutTicks = 200)
    public static void seedGrowsLaysOpenAndIsHarvested(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        IronGolem g = golem(helper, 4.5, 5.5), other = golem(helper, 7.2, 5.5);
        float plain = struck(w, g, 10);
        FrostScene s = FrostScene.seed(w, ModSpells.HEXAGONAL_SEED.get(), 8);
        helper.assertTrue(s != null, "no one to sow it on");
        helper.runAfterDelay(FrostScene.SEED_GROWS + 3, () -> helper.assertTrue(s.count() == 1, "left alone it grew " + s.count() + " facets"));
        for (int i = 0; i < 5; i++) {
            helper.runAfterDelay(FrostScene.SEED_GROWS + 8 + i * 10, () -> struck(w, g, 1));
        }
        helper.runAfterDelay(FrostScene.SEED_GROWS + 70, () -> {
            helper.assertTrue(s.state() == 0 && s.count() == FrostScene.FACETS, "after five blows of the caster's it has " + s.count() + " facets");
            float open = struck(w, g, 10);
            helper.assertTrue(open > plain * 1.12f, "with six facets a blow takes " + open + ", it took " + plain);
            w.setHealth(4);
            float before = g.getHealth();
            g.invulnerableTime = 0;
            s.burst();
            helper.assertTrue(before - g.getHealth() > 6 && g.hasEffect(ModEffects.STUNNED) && FrostScene.cold(g) == 3, "harvested whole, it took " + (before - g.getHealth()) + ", cold " + FrostScene.cold(g));
            helper.assertTrue(hurt(other) && FrostScene.cold(other) == 1, "its needles did not reach the one beside");
            helper.assertTrue(w.getHealth() >= 9, "the caster got nothing back (" + w.getHealth() + ")");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "frost_seed_leaps", timeoutTicks = 120)
    public static void seedLeapsFromTheDead(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        IronGolem g = golem(helper, 4.5, 5.5), other = golem(helper, 7.2, 5.5);
        FrostScene s = FrostScene.seed(w, ModSpells.HEXAGONAL_SEED.get(), 8);
        helper.assertTrue(s != null && s.targetId() == g.getId(), "no one to sow it on");
        for (int i = 0; i < 4; i++) {
            helper.runAfterDelay(2 + i * 10, () -> struck(g, w, 1));
        }
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(s.count() >= 4, "four blows of theirs grew " + s.count() + " facets");
            g.kill();
        });
        helper.runAfterDelay(46, () -> {
            helper.assertTrue(s.state() == 0 && s.targetId() == other.getId() && s.count() >= 2 && s.count() <= 3, "it did not go to the next one (state " + s.state() + ", " + s.count() + " facets)");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "frost_vault", timeoutTicks = 60)
    public static void vaultHardensThenShatters(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        IronGolem g = golem(helper, 4.5, 6.5);
        w.setHealth(w.getMaxHealth());
        FrostScene s = FrostScene.vault(w, ModSpells.BLUE_VAULT.get(), 5);
        float first = struck(g, w, 2);
        for (int i = 0; i < 4; i++) {
            struck(g, w, 1);
        }
        float later = struck(g, w, 2);
        helper.assertTrue(later < first * .75f && s.state() == 0, "the first blow took " + first + ", the sixth " + later);
        struck(g, w, w.getMaxHealth() * .4f);
        helper.assertTrue(s.state() == 1, "a great blow did not break it");
        done(helper);
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "frost_mist", timeoutTicks = 60)
    public static void whiteoutBlindsFoesOnly(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        w.setXRot(30);
        IronGolem g = golem(helper, 4.5, 7.5);
        g.setTarget(w);
        FrostScene.whiteout(w, ModSpells.WHITEOUT.get(), 5);
        helper.runAfterDelay(14, () -> {
            helper.assertTrue(FrostScene.blind(g, 5.5) && !FrostScene.blind(g, 3) && !FrostScene.blind(w, 5.5), "it blinds the wrong ones");
            helper.assertTrue(g.getTarget() == null, "a foe in the mist still aims at its caster");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "frost_tide", timeoutTicks = 60)
    public static void arrestedTideIsGround(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        w.setXRot(-20);
        FrostScene s = FrostScene.tide(w, ModSpells.ARRESTED_TIDE.get(), 5, List.of());
        helper.runAfterDelay(FrostScene.TIDE_RISES + 4, () -> {
            float[][] p = s.path();
            helper.assertTrue(p.length == FrostScene.TIDE_STEPS + 1 && p[p.length - 1][1] > 4, "it does not go up (" + p.length + " steps, " + p[p.length - 1][1] + ")");
            Vec3 at = s.position().add(p[20][0], p[20][1], p[20][2]);
            List<VoxelShape> found = new ArrayList<>();
            s.fills(new AABB(at, at).inflate(.3), found);
            helper.assertTrue(!found.isEmpty(), "there is nothing to stand on");
            s.discard();
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "frost_tide_flat", timeoutTicks = 60)
    public static void arrestedTideStandsOverTheGround(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        w.setXRot(12);
        FrostScene s = FrostScene.tide(w, ModSpells.ARRESTED_TIDE.get(), 5, List.of());
        helper.runAfterDelay(3, () -> {
            float[][] p = s.path();
            helper.assertTrue(p[1][1] < .5 && p[10][1] > .7 && p[10][1] < 2, "looking down before them, the wave is " + p[1][1] + ", then " + p[10][1] + " high");
            s.discard();
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "frost_aim", timeoutTicks = 60)
    public static void whatIsLaidLandsUnderTheOneLookedAt(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        IronGolem g = golem(helper, 4.5, 5.5);
        FrostScene s = FrostScene.supercool(w, ModSpells.SUPERCOOLING.get(), 6);
        helper.assertTrue(s.position().distanceTo(g.position()) < .5, "looking at " + g.position() + ", it was laid at " + s.position());
        done(helper);
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "frost_wake", timeoutTicks = 60)
    public static void silverWakeLeavesARoad(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        w.setNoAi(false);
        Vec3 from = w.position();
        FrostScene s = FrostScene.wake(w, ModSpells.SILVER_WAKE.get(), 5);
        helper.runAfterDelay(14, () -> {
            helper.assertTrue(FrostScene.skating(w) == s && s.path().length >= 1, "the caster does not skate");
            helper.assertTrue(w.position().distanceTo(from) > 1.5 && s.path().length > 3, "gone " + w.position().distanceTo(from) + " blocks, a road of " + s.path().length);
            s.discard();
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "frost_cool", timeoutTicks = 80)
    public static void supercoolingLeapsFromBodyToBody(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, .8);
        w.setXRot(30);
        IronGolem a = golem(helper, 2.5, 6), b = golem(helper, 5, 6.5), c = golem(helper, 7.4, 6);
        FrostScene s = FrostScene.supercool(w, ModSpells.SUPERCOOLING.get(), 6);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(s.state() == 0 && !a.hasEffect(ModEffects.STUNNED), "it did not wait for a blow");
            struck(w, a, 1);
            helper.assertTrue(s.state() == 1, "the blow did not set it off");
        });
        helper.runAfterDelay(24, () -> {
            helper.assertTrue(a.hasEffect(ModEffects.STUNNED) && b.hasEffect(ModEffects.STUNNED) && c.hasEffect(ModEffects.STUNNED), "it did not take them all");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "frost_silence", timeoutTicks = 280)
    public static void greatSilenceComesDown(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        IronGolem g = golem(helper, 4.5, 6.5);
        FrostScene s = FrostScene.silence(w, ModSpells.GREAT_SILENCE.get(), 14);
        helper.runAfterDelay(FrostScene.HUSH + 5, () -> {
            helper.assertTrue(FrostScene.cold(g) >= 1, "its foes are not cold");
            int cold = FrostScene.cold(g);
            w.setHealth(w.getMaxHealth());
            struck(g, w, 1);
            helper.assertTrue(FrostScene.cold(g) > cold, "a blow cost nothing there");
        });
        helper.runAfterDelay(FrostScene.LANDS + 4, () -> {
            helper.assertTrue(hurt(g) && FrostScene.cold(g) == 0, "it landed on nothing (health " + g.getHealth() + ", cold " + FrostScene.cold(g) + ", state " + s.state() + ")");
            done(helper);
        });
    }
}
