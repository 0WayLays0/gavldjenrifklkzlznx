package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.polluted.PollutedScene;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.polluted.ContagionSpell;
import com.waylays.arcanes.spells.polluted.PollutedSpell;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Server-side checks run by CI for Polluted Magic: four spells, all of the school, and all four blind; the miasma poisons, sickens and
 * slows (the longer one stays) everyone in it but its caster; its lightning strikes the caster's own ally (a team-mate
 * Iron's would spare); the undead, whom poison cannot touch, are withered instead; the contagion jumps from one to the
 * next and never to the caster; the storm strikes the nearest round its eye; the collapse does nothing while it
 * gathers, then bursts and leaves a miasma behind. Pigs stand in for the victims (a husk is immune to poison).
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class PollutedGameTests {
    private PollutedGameTests() {}

    private static Witch caster(GameTestHelper helper, double x, double z) {
        Witch w = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(x, 2, z));
        w.setYRot(0);
        return w;
    }

    private static Pig pig(GameTestHelper helper, double x, double z) {
        return helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(x, 2, z));
    }

    private static Vec3 at(GameTestHelper helper, double x, double z) {
        return helper.absoluteVec(new Vec3(x, 2, z));
    }

    private static boolean hurt(LivingEntity e) {
        return !e.isAlive() || e.getHealth() < e.getMaxHealth();
    }

    private static AbstractSpell spell(DeferredHolder<AbstractSpell, AbstractSpell> h) {
        return h.get();
    }

    private static void done(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void pollutedMagicHasFourSpells(GameTestHelper helper) {
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            AbstractSpell s = SpellRegistry.getSpell(entry.getId());
            if (s.getSchoolType() == ModSchools.POLLUTED.get()) {
                helper.assertTrue(s instanceof PollutedSpell, entry.getId() + " is of the school but not a polluted spell");
                count++;
            }
        }
        helper.assertTrue(count == 4, "expected 4 Polluted Magic spells, found " + count);
        helper.succeed();
    }

    /** Everyone in the miasma but its caster breathes it: poisoned, then sick, then slowed the longer they stay. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "polluted_miasma", timeoutTicks = 120)
    public static void miasmaSparesNoOneButItsCaster(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        Pig a = pig(helper, 6.5, 4.5);
        Pig b = pig(helper, 4.5, 2.5);
        PollutedScene.spawn(helper.getLevel(), w, spell(ModSpells.RED_MIASMA), PollutedScene.Kind.MIASMA, at(helper, 4.5, 4.5), 4, 200, 0, 0);
        helper.runAfterDelay(PollutedScene.BREATH_EVERY * 3 + 2, () -> {
            helper.assertTrue(a.hasEffect(MobEffects.POISON) && b.hasEffect(MobEffects.POISON), "the miasma did not poison those in it");
            helper.assertTrue(a.hasEffect(MobEffects.BLINDNESS) && b.hasEffect(MobEffects.BLINDNESS), "the miasma did not blind those in it");
            helper.assertTrue(!w.hasEffect(MobEffects.BLINDNESS), "the miasma blinded its caster");
            helper.assertTrue(a.hasEffect(MobEffects.CONFUSION), "breathing the miasma did not sicken");
            helper.assertTrue(!w.hasEffect(MobEffects.POISON) && !w.hasEffect(MobEffects.CONFUSION), "the miasma touched its caster");
            helper.assertTrue(!a.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "slowed before being in it long");
        });
        helper.runAfterDelay(PollutedScene.SLOW_1 + PollutedScene.BREATH_EVERY + 2, () -> {
            helper.assertTrue(a.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "staying in the miasma did not slow (exposure "
                    + PollutedScene.exposure(a) + ")");
            helper.assertTrue(!w.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the miasma slowed its caster");
            done(helper);
        });
    }

    /** The miasma's lightning strikes the caster's team-mate too, whom Iron's own damage would spare. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "polluted_ally", timeoutTicks = 80)
    public static void miasmaStrikesTheCastersAllyToo(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        Pig ally = pig(helper, 5.5, 4.5);
        Scoreboard board = helper.getLevel().getScoreboard();
        String name = "polluted_test_" + Integer.toHexString(helper.getLevel().random.nextInt());
        PlayerTeam team = board.addPlayerTeam(name);
        team.setAllowFriendlyFire(false);
        board.addPlayerToTeam(w.getScoreboardName(), team);
        board.addPlayerToTeam(ally.getScoreboardName(), team);
        try {
            helper.assertTrue(SpellUtil.isAlly(w, ally), "the team did not make the pig the witch's ally (test setup)");
        } catch (RuntimeException e) {
            board.removePlayerTeam(team);
            throw e;
        }
        PollutedScene s = PollutedScene.spawn(helper.getLevel(), w, spell(ModSpells.RED_MIASMA), PollutedScene.Kind.MIASMA, at(helper, 4.5, 4.5), 4,
                200, 3, 0);
        helper.runAfterDelay(PollutedScene.MIASMA_STRIKE_EVERY + 2, () -> {
            try {
                helper.assertTrue(ally.hasEffect(MobEffects.POISON), "the miasma spared the caster's ally");
                // The ally is the only one in it: the strike was on them (the poison wounds too, so health alone tells nothing)
                helper.assertTrue(s.strikes() > 0, "the miasma's lightning spared the caster's ally");
                helper.assertTrue(!hurt(w), "the miasma's lightning struck its caster");
            } finally {
                board.removePlayerTeam(team);
            }
            done(helper);
        });
    }

    /** The undead, whom poison cannot touch, are withered by the smoke instead. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "polluted_undead", timeoutTicks = 60)
    public static void theUndeadAreWithered(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Husk h = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(4.5, 2, 4.5));
        PollutedScene.spawn(helper.getLevel(), w, spell(ModSpells.RED_MIASMA), PollutedScene.Kind.MIASMA, at(helper, 4.5, 4.5), 3, 200, 0, 0);
        helper.runAfterDelay(PollutedScene.BREATH_EVERY + 2, () -> {
            helper.assertTrue(h.hasEffect(MobEffects.WITHER), "the smoke did nothing to the undead husk");
            done(helper);
        });
    }

    /** The contagion jumps from the first to the one beside it, then on to the next, and never to the caster. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "polluted_contagion", timeoutTicks = 100)
    public static void contagionSpreadsButNeverToTheCaster(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 2.5, 4.5);
        Pig first = pig(helper, 4.5, 4.5);
        Pig second = pig(helper, 6.5, 4.5);
        Pig third = pig(helper, 8.3, 6.3);
        ContagionSpell contagion = (ContagionSpell) ModSpells.CONTAGION.get();
        PollutedScene s = contagion.infect(helper.getLevel(), 1, w, first);
        helper.assertTrue(first.hasEffect(MobEffects.BLINDNESS), "the contagion did not blind the first at once");
        helper.assertTrue(first.distanceTo(third) > PollutedScene.CONTAGION_REACH && second.distanceTo(third) <= PollutedScene.CONTAGION_REACH,
                "the pigs stand wrong (test setup)");
        helper.runAfterDelay(PollutedScene.CONTAGION_EVERY + 2, () -> {
            helper.assertTrue(hurt(first), "the contagion did not bite the first");
            helper.assertTrue(s.holds(second), "the contagion did not jump to the one beside the first");
            helper.assertTrue(!s.holds(third), "the contagion jumped too far");
            helper.assertTrue(!s.holds(w) && !hurt(w), "the contagion caught its caster");
        });
        helper.runAfterDelay(PollutedScene.CONTAGION_EVERY * 2 + 2, () -> {
            helper.assertTrue(second.hasEffect(MobEffects.BLINDNESS) && !w.hasEffect(MobEffects.BLINDNESS), "the contagion must blind the second, never its caster");
            helper.assertTrue(s.holds(third), "the contagion did not go on from the second to the third");
            helper.assertTrue(!s.holds(w), "the contagion caught its caster");
            done(helper);
        });
    }

    /** The storm's crescents strike those round its eye, never the eye. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "polluted_storm", timeoutTicks = 60)
    public static void crimsonStormStrikesRoundItsEye(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        Pig near = pig(helper, 6.5, 4.5);
        Pig far = pig(helper, 4.5, 8.5);
        PollutedScene s = PollutedScene.spawn(helper.getLevel(), w, spell(ModSpells.CRIMSON_STORM), PollutedScene.Kind.STORM, w.position(),
                PollutedScene.STORM_R, 100, 3, 0);
        helper.runAfterDelay(PollutedScene.STORM_EVERY + 2, () -> {
            helper.assertTrue(s.strikes() >= 2, "the storm did not strike both round its eye (" + s.strikes() + " struck)");
            helper.assertTrue(hurt(near) && hurt(far), "the storm did not strike those round its eye");
            helper.assertTrue(near.hasEffect(MobEffects.BLINDNESS) && far.hasEffect(MobEffects.BLINDNESS), "the storm did not blind those round its eye");
            helper.assertTrue(!hurt(w) && !w.hasEffect(MobEffects.BLINDNESS), "the storm struck or blinded its own eye");
            done(helper);
        });
    }

    /** The collapse hurts no one while it gathers, then bursts and leaves a miasma where it was. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "polluted_collapse", timeoutTicks = 120)
    public static void scarletCollapseGathersThenBursts(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 7.5, 4.5);
        Vec3 c = at(helper, 4.5, 4.5);
        PollutedScene.spawn(helper.getLevel(), w, spell(ModSpells.SCARLET_COLLAPSE), PollutedScene.Kind.COLLAPSE, c, 9,
                PollutedScene.COLLAPSE_GATHER + PollutedScene.COLLAPSE_AFTER, 8, 0);
        helper.runAfterDelay(PollutedScene.COLLAPSE_GATHER - 10, () -> helper.assertTrue(!hurt(p), "the collapse struck before it burst"));
        helper.runAfterDelay(PollutedScene.COLLAPSE_GATHER + 2, () -> {
            helper.assertTrue(hurt(p), "the collapse's burst did not strike the pig");
            helper.assertTrue(p.hasEffect(MobEffects.BLINDNESS), "the collapse's burst did not blind the pig");
            helper.assertTrue(!hurt(w), "the collapse struck its caster");
            boolean lingers = !helper.getLevel().getEntitiesOfClass(PollutedScene.class, new net.minecraft.world.phys.AABB(c, c).inflate(2),
                    s -> s.getKind() == PollutedScene.Kind.MIASMA).isEmpty();
            helper.assertTrue(lingers, "the collapse left no miasma behind");
            done(helper);
        });
    }
}
