package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesConfig;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.rune.RuneArt;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.rune.ArcaneDomeSpell;
import com.waylays.arcanes.spells.rune.EquivalentExchangeSpell;
import com.waylays.arcanes.spells.rune.RuneCategory;
import com.waylays.arcanes.spells.rune.RuneDebts;
import com.waylays.arcanes.spells.rune.RuneSpell;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.EnumMap;
import java.util.Map;

/**
 * Server-side checks run by CI for the newer Rune Magic spells (RuneArt): every rune spell has its kind, at least three
 * of each and five of Alchemy; the crows strike what is in their line; the chains hold their prey; the rupture throws up
 * what it reaches; the aegis stops arrows; the counter rune takes a blow and answers it; the soul link moves half a blow
 * onto the caster; the transmutation circle takes a foe's strength for two points of the caster's life; the equivalent
 * exchange gives back more than was given; the philosopher's ward keeps its bearer from dying once; the Arcane Dome rises
 * from its marks, poisons the foe inside, and its price is taken (maximum health and no spell). Each test runs alone.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class RuneArtGameTests {
    private RuneArtGameTests() {}

    private static Witch caster(GameTestHelper helper, double x, double z) {
        Witch w = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(x, 2, z));
        w.setYRot(0);
        return w;
    }

    private static Husk husk(GameTestHelper helper, double x, double z) {
        return helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(x, 2, z));
    }

    private static boolean hurt(LivingEntity e) {
        return !e.isAlive() || e.getHealth() < e.getMaxHealth();
    }

    private static Vec3 at(GameTestHelper helper, double x, double z) {
        return helper.absoluteVec(new Vec3(x, 2, z));
    }

    private static AbstractSpell spell(DeferredHolder<AbstractSpell, AbstractSpell> h) {
        return h.get();
    }

    private static void done(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void everyRuneSpellHasItsKind(GameTestHelper helper) {
        Map<RuneCategory, Integer> count = new EnumMap<>(RuneCategory.class);
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            if (SpellRegistry.getSpell(entry.getId()) instanceof RuneSpell r) {
                helper.assertTrue(r.category() != null, entry.getId() + " has no kind");
                count.merge(r.category(), 1, Integer::sum);
            }
        }
        for (RuneCategory c : RuneCategory.values()) {
            int n = count.getOrDefault(c, 0);
            helper.assertTrue(c == RuneCategory.ALCHEMY ? n == 5 : n >= 6, "expected more " + c + " rune spells, found " + n);
        }
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "rune_crows", timeoutTicks = 60)
    public static void runeCrowsStrikeTheirLine(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, .5);
        Husk h = husk(helper, 4.5, 6.5);
        RuneArt.spawn(helper.getLevel(), w, spell(ModSpells.RUNE_CROWS), RuneArt.Kind.CROWS, at(helper, 4.5, 1).add(0, 1, 0), new Vec3(0, 0, 1), 1,
                RuneArt.CROWS_FLIGHT + RuneArt.CROWS_AFTER, 6);
        helper.runAfterDelay(RuneArt.CROWS_FLIGHT + 2, () -> {
            helper.assertTrue(hurt(h) && h.hasEffect(MobEffects.WEAKNESS), "the crows did not strike and weaken the husk in their line");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "rune_chains", timeoutTicks = 80)
    public static void spectralChainsHoldTheirPrey(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, .5, .5);
        Husk h = husk(helper, 5.5, 5.5);
        RuneArt chains = RuneArt.spawn(helper.getLevel(), w, spell(ModSpells.SPECTRAL_CHAINS), RuneArt.Kind.CHAINS, at(helper, 4.5, 4.5), new Vec3(0, 0, 1),
                RuneArt.CHAINS_R, RuneArt.CHAINS_RISE + 60, 4);
        helper.runAfterDelay(RuneArt.CHAINS_RISE + RuneArt.CHAINS_EVERY + 2, () -> {
            helper.assertTrue(chains.holds(h), "the chains did not take the husk");
            helper.assertTrue(hurt(h), "the chains did not bite");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "rune_rupture", timeoutTicks = 60)
    public static void runeRuptureThrowsUpWhatItReaches(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, .5, .5);
        Husk h = husk(helper, 6.5, 4.5);
        RuneArt.spawn(helper.getLevel(), w, spell(ModSpells.RUNE_RUPTURE), RuneArt.Kind.RUPTURE, at(helper, 4.5, 4.5), new Vec3(0, 0, 1), 4, RuneArt.RUPTURE_TIME,
                6);
        helper.runAfterDelay(RuneArt.RUPTURE_WAVE + 2, () -> {
            helper.assertTrue(hurt(h), "the spikes did not strike the husk they reached");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "rune_aegis", timeoutTicks = 60)
    public static void runeAegisStopsArrows(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 5.5);
        RuneArt.spawn(helper.getLevel(), w, spell(ModSpells.RUNE_AEGIS), RuneArt.Kind.AEGIS, w.position(), new Vec3(0, 0, 1), RuneArt.AEGIS_R, 100, 1);
        Arrow arrow = new Arrow(EntityType.ARROW, helper.getLevel());
        // Inside the structure: the test's barrier walls round it would catch an arrow from outside
        Vec3 from = at(helper, 4.5, .6).add(0, 1, 0);
        arrow.moveTo(from.x, from.y, from.z);
        arrow.setDeltaMovement(0, 0, 1.2);
        helper.getLevel().addFreshEntity(arrow);
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(!arrow.isAlive(), "the arrow went through the aegis");
            helper.assertTrue(!hurt(w), "the caster inside the aegis was struck");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "rune_counter", timeoutTicks = 60)
    public static void counterRuneTakesTheBlowAndAnswers(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        Husk h = husk(helper, 4.5, 6.5);
        RuneArt.spawn(helper.getLevel(), w, spell(ModSpells.COUNTER_RUNE), RuneArt.Kind.COUNTER, w.position(), new Vec3(0, 0, 1), 1, 100, 3);
        helper.runAfterDelay(2, () -> {
            float before = w.getHealth();
            w.hurt(helper.getLevel().damageSources().mobAttack(h), 6);
            helper.assertTrue(w.getHealth() >= before, "the counter rune did not take the blow");
            helper.assertTrue(hurt(h), "the counter rune did not answer the husk");
            // It answers once: the next blow lands
            w.invulnerableTime = 0;
            w.hurt(helper.getLevel().damageSources().mobAttack(h), 4);
            helper.assertTrue(w.getHealth() < before, "the counter rune took a second blow");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "rune_link", timeoutTicks = 40)
    public static void soulLinkSharesTheBlow(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 2.5, 2.5);
        Witch ally = caster(helper, 6.5, 6.5);
        RuneArt.spawn(helper.getLevel(), w, spell(ModSpells.SOUL_LINK), RuneArt.Kind.LINK, w.position(), new Vec3(0, 0, 1), 1, 200, 1).setTarget(ally);
        helper.runAfterDelay(2, () -> {
            float casterBefore = w.getHealth(), allyBefore = ally.getHealth();
            ally.hurt(helper.getLevel().damageSources().generic(), 8);
            float allyLost = allyBefore - ally.getHealth(), casterLost = casterBefore - w.getHealth();
            helper.assertTrue(allyLost > 3.5f && allyLost < 4.5f, "the ally lost " + allyLost + ", not half the blow");
            helper.assertTrue(casterLost > 3.5f, "the caster took " + casterLost + " of the blow");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "rune_transmute", timeoutTicks = 60)
    public static void transmutationTakesAFoesStrength(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, .5, .5);
        Husk h = husk(helper, 4.5, 4.5);
        h.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 1));
        float before = w.getHealth();
        RuneArt.spawn(helper.getLevel(), w, spell(ModSpells.TRANSMUTATION_CIRCLE), RuneArt.Kind.TRANSMUTE, at(helper, 4.5, 4.5), new Vec3(0, 0, 1),
                RuneArt.TRANSMUTE_R, 100, 1);
        helper.runAfterDelay(RuneArt.TRANSMUTE_EVERY + 2, () -> {
            helper.assertTrue(!h.hasEffect(MobEffects.DAMAGE_BOOST), "the husk kept its strength");
            helper.assertTrue(w.hasEffect(MobEffects.DAMAGE_BOOST), "the caster did not get the strength");
            helper.assertTrue(w.getHealth() <= before - 1.9f, "the strength was not paid for");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "rune_exchange", timeoutTicks = 40)
    public static void equivalentExchangeGivesBackMore(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 2.5, 2.5);
        Witch ally = caster(helper, 6.5, 6.5);
        ally.setHealth(4);
        ally.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 0));
        float casterBefore = w.getHealth();
        float given = ((EquivalentExchangeSpell) ModSpells.EQUIVALENT_EXCHANGE.get()).exchange(helper.getLevel(), 1, w, ally);
        helper.assertTrue(Math.abs(casterBefore - w.getHealth() - given) < .01f, "the caster did not give what was given");
        helper.assertTrue(ally.getHealth() - 4 > given * 1.4f, "the ally did not get back more than was given (" + (ally.getHealth() - 4) + " for " + given + ")");
        helper.assertTrue(!ally.hasEffect(MobEffects.POISON), "the ally was not cleansed");
        done(helper);
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "rune_philosopher", timeoutTicks = 20)
    public static void philosophersWardKeepsFromDyingOnce(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Husk h = husk(helper, 4.5, 4.5);
        h.getPersistentData().putLong(RuneDebts.WARD, helper.getLevel().getGameTime() + 200);
        h.hurt(helper.getLevel().damageSources().generic(), 500);
        helper.assertTrue(h.isAlive() && h.getHealth() > 0, "the ward did not keep the husk from dying");
        h.invulnerableTime = 0;
        h.hurt(helper.getLevel().damageSources().generic(), 500);
        helper.assertTrue(!h.isAlive(), "the ward kept the husk from dying twice");
        done(helper);
    }

    /** The dome rises from its marks, poisons the foe inside; its caster pays: maximum health and no spell. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "rune_dome", timeoutTicks = 80)
    public static void arcaneDomeRisesAndIsPaidFor(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        ServerPlayer p = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "dome_tester"));
        Vec3 c = at(helper, 4.5, 4.5);
        p.moveTo(c.x - 3, c.y, c.z);
        // A pig: a husk, undead, is immune to poison
        Pig h = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(4.5, 2, 4.5));
        ArcaneDomeSpell dome = (ArcaneDomeSpell) ModSpells.ARCANE_DOME.get();
        int need = ArcanesConfig.domeMarks();
        RuneArt raised = null;
        double maxBefore = p.getAttributeValue(Attributes.MAX_HEALTH);
        try {
            for (int k = 0; k < need; k++) {
                double a = k * Math.PI * 2 / need;
                raised = dome.lay(helper.getLevel(), 1, p, c.add(Math.cos(a) * 4.5, 0, Math.sin(a) * 4.5));
                helper.assertTrue((raised == null) == (k < need - 1), "the dome rose after mark " + (k + 1) + " of " + need);
            }
            helper.assertTrue(raised != null && raised.getKind() == RuneArt.Kind.DOME, "no dome rose");
            helper.assertTrue(ArcaneDomeSpell.marks(helper.getLevel(), p).isEmpty(), "the marks are still there");
            double maxAfter = p.getAttributeValue(Attributes.MAX_HEALTH);
            helper.assertTrue(maxBefore - maxAfter >= Math.min(ArcanesConfig.domeHealthLoss(), maxBefore - 2) - .01,
                    "the dome's price was not taken from the caster's health (" + maxBefore + " -> " + maxAfter + ")");
            helper.assertTrue(ArcanesConfig.domeLockHours() <= 0 || RuneDebts.lockedUntil(helper.getLevel().getServer(), p.getUUID()) > System.currentTimeMillis(),
                    "the caster can still cast");
        } catch (RuntimeException e) {
            RuneDebts.data(helper.getLevel().getServer()).forgive(p.getUUID());
            throw e;
        }
        helper.runAfterDelay(RuneArt.DOME_EVERY + 2, () -> {
            RuneDebts.data(helper.getLevel().getServer()).forgive(p.getUUID());
            p.getAttribute(Attributes.MAX_HEALTH).removeModifier(ArcanesOublies.id("rune_debt"));
            helper.assertTrue(h.hasEffect(MobEffects.POISON), "the dome did not poison the pig inside");
            done(helper);
        });
    }
}
