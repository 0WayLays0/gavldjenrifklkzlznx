package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesConfig;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.rune.AlchemyRite;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.rune.AlchemyPrices;
import com.waylays.arcanes.spells.rune.ArcaneDomeSpell;
import com.waylays.arcanes.spells.rune.JudgementPortalSpell;
import com.waylays.arcanes.spells.rune.PhilosophersStoneSpell;
import com.waylays.arcanes.spells.rune.RuneDebts;
import com.waylays.arcanes.spells.rune.RuneSpell;
import com.waylays.arcanes.spells.rune.SacrificeSpell;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Server-side checks run by CI for the runes of Alchemy: the Arcane Dome rises from its six marks, casts the offensive
 * runes at the foe inside and takes its price (no magic for ten minutes; never in creative; the staff's pardon lifts
 * it); the Sacrifice takes a sense, its legs strike a foe near (withered or in darkness) and it ends when cast again,
 * the sense given back; the Portal of Judgement swallows a foe into the void and puts it back, weighs on its caster,
 * cleanses its caster or bursts without breaking a block; the Philosopher's Stone paralyses and poisons whom it strikes
 * until its caster has taken enough blows, and its caster pays. Each test runs alone.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class AlchemyGameTests {
    private AlchemyGameTests() {}

    private static Witch caster(GameTestHelper helper, double x, double z) {
        Witch w = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(x, 2, z));
        w.setYRot(0);
        return w;
    }

    private static Pig pig(GameTestHelper helper, double x, double z) {
        return helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(x, 2, z));
    }

    private static boolean hurt(LivingEntity e) {
        return !e.isAlive() || e.getHealth() < e.getMaxHealth();
    }

    private static Vec3 at(GameTestHelper helper, double x, double z) {
        return helper.absoluteVec(new Vec3(x, 2, z));
    }

    private static void done(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        helper.succeed();
    }

    private static ServerPlayer tester(GameTestHelper helper, String name) {
        return net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), name));
    }

    /** Six marks raise the dome; it casts the offensive runes at the husk inside; its caster can use no magic for ten minutes. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "alchemy_dome", timeoutTicks = 200)
    public static void arcaneDomeRisesStrikesAndLocks(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        helper.assertTrue(RuneSpell.domeRunes().size() >= 6, "the dome knows only " + RuneSpell.domeRunes().size() + " offensive runes");
        ServerPlayer p = tester(helper, "dome_tester");
        ServerPlayer god = tester(helper, "dome_creative");
        god.getAbilities().instabuild = true;
        Vec3 c = at(helper, 4.5, 4.5);
        p.moveTo(c.x - 3, c.y, c.z);
        god.moveTo(c.x + 3, c.y, c.z);
        // A sturdy foe in the middle (a pig would fall at the first rune, and a dome casts only at those still inside)
        net.minecraft.world.entity.monster.Husk pig = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(4.5, 2, 4.5));
        var health = pig.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.setBaseValue(400);
        }
        pig.setHealth(400);
        ArcaneDomeSpell spell = (ArcaneDomeSpell) ModSpells.ARCANE_DOME.get();
        int need = ArcanesConfig.domeMarks();
        AlchemyRite dome = null;
        try {
            for (int k = 0; k < need; k++) {
                double a = k * Math.PI * 2 / need;
                dome = spell.lay(helper.getLevel(), 1, p, c.add(Math.cos(a) * 4.5, 0, Math.sin(a) * 4.5));
                helper.assertTrue((dome == null) == (k < need - 1), "the dome rose after mark " + (k + 1) + " of " + need);
            }
            helper.assertTrue(dome != null && dome.getKind() == AlchemyRite.Kind.DOME, "no dome rose");
            helper.assertTrue(dome.getSize() >= 6, "the dome is too small: " + dome.getSize());
            helper.assertTrue(ArcaneDomeSpell.marks(helper.getLevel(), p).isEmpty(), "the marks are still there");
            long left = RuneDebts.lockedUntil(helper.getLevel().getServer(), p.getUUID()) - System.currentTimeMillis();
            helper.assertTrue(left > 9 * 60_000L && left <= 10 * 60_000L + 5000, "the caster is not kept from magic for ten minutes (" + left + " ms)");
            // In creative, no price
            AlchemyRite second = null;
            for (int k = 0; k < need; k++) {
                double a = k * Math.PI * 2 / need;
                second = spell.lay(helper.getLevel(), 1, god, c.add(20 + Math.cos(a) * 4.5, 0, Math.sin(a) * 4.5));
            }
            helper.assertTrue(second != null, "no dome rose for the creative player");
            second.discard();
            helper.assertTrue(RuneDebts.lockedUntil(helper.getLevel().getServer(), god.getUUID()) < System.currentTimeMillis(),
                    "the creative player was kept from magic");
            // The staff's pardon lifts it
            AlchemyPrices.pardon(p);
            helper.assertTrue(RuneDebts.lockedUntil(helper.getLevel().getServer(), p.getUUID()) < System.currentTimeMillis(), "the pardon did not lift the lock");
        } finally {
            RuneDebts.data(helper.getLevel().getServer()).forgive(p.getUUID());
        }
        // The runes it casts (a caster who stays in the world: a fake player is not in it, and the dome falls without its caster)
        Witch w = caster(helper, 1.5, 1.5);
        AlchemyRite raised = null;
        for (int k = 0; k < need; k++) {
            double a = k * Math.PI * 2 / need;
            raised = spell.lay(helper.getLevel(), 1, w, c.add(Math.cos(a) * 4.5, 0, Math.sin(a) * 4.5));
        }
        helper.assertTrue(raised != null, "no dome rose for the witch");
        AlchemyRite witchDome = raised;
        helper.runAfterDelay(AlchemyRite.DOME_EVERY * 3 + 15, () -> {
            helper.assertTrue(witchDome.isAlive(), "the dome fell");
            helper.assertTrue(witchDome.strikes() >= 2, "the dome cast " + witchDome.strikes() + " runes at the husk");
            helper.assertTrue(hurt(pig) || pig.hasEffect(ModEffects.PETRIFIED) || !pig.getActiveEffects().isEmpty(), "the dome's runes did nothing to the husk");
            done(helper);
        });
    }

    /** A sense is taken; the legs strike the pig near (withered or in darkness); cast again, they go and the sense comes back. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "alchemy_sacrifice", timeoutTicks = 80)
    public static void sacrificeLegsStrikeAndEnd(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 2.5, 4.5);
        Pig pig = pig(helper, 5.5, 4.5);
        double maxBefore = w.getAttributeValue(Attributes.MAX_HEALTH);
        SacrificeSpell spell = (SacrificeSpell) ModSpells.SACRIFICE.get();
        AlchemyRite legs = spell.toggle(helper.getLevel(), 1, w);
        helper.assertTrue(legs != null && AlchemyRite.legsOf(w) == legs, "no legs");
        AlchemyRite.Sense sense = legs.sense();
        boolean taken = switch (sense) {
            case BLINDNESS -> w.hasEffect(MobEffects.BLINDNESS);
            case SLOWNESS -> w.hasEffect(MobEffects.MOVEMENT_SLOWDOWN);
            case NAUSEA -> w.hasEffect(MobEffects.CONFUSION);
            case HEALTH -> w.getAttributeValue(Attributes.MAX_HEALTH) < maxBefore - 1;
        };
        helper.assertTrue(taken, "the sacrifice of " + sense + " was not taken");
        helper.runAfterDelay(AlchemyRite.LEGS_EVERY * 2 + 2, () -> {
            helper.assertTrue(hurt(pig), "the legs did not strike the pig");
            helper.assertTrue(pig.hasEffect(MobEffects.WITHER) || pig.hasEffect(MobEffects.DARKNESS), "the pig was neither withered nor darkened");
            helper.assertTrue(spell.toggle(helper.getLevel(), 1, w) == null, "casting it again did not end it");
            helper.runAfterDelay(2, () -> {
                helper.assertTrue(AlchemyRite.legsOf(w) == null, "the legs are still there");
                helper.assertTrue(Math.abs(w.getAttributeValue(Attributes.MAX_HEALTH) - maxBefore) < .01, "the health was not given back");
                done(helper);
            });
        });
    }

    /** A player's legs (here a witch's, told to wait as those do) leave the pig alone till they are told, then strike it once. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "alchemy_sacrifice_click", timeoutTicks = 100)
    public static void sacrificeLegsWaitForTheClick(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 2.5, 4.5);
        Pig pig = pig(helper, 5.5, 4.5);
        AlchemyRite legs = ((SacrificeSpell) ModSpells.SACRIFICE.get()).toggle(helper.getLevel(), 1, w);
        helper.assertTrue(legs != null, "no legs");
        legs.waitForOrders();
        helper.runAfterDelay(AlchemyRite.LEGS_EVERY * 4, () -> {
            helper.assertTrue(!hurt(pig) && legs.strikes() == 0, "the legs struck without being told");
            legs.strike();
            helper.runAfterDelay(4, () -> {
                helper.assertTrue(hurt(pig) && legs.strikes() == 1, "told to strike once, the legs struck " + legs.strikes() + " time(s)");
                // Thrown back by the blow (off the platform, it would hurt itself): put again where they could reach it
                pig.setDeltaMovement(Vec3.ZERO);
                pig.setPos(at(helper, 5.5, 4.5));
                pig.setHealth(pig.getMaxHealth());
                helper.runAfterDelay(AlchemyRite.LEGS_SAME + 6, () -> {
                    helper.assertTrue(legs.strikes() == 1, "the legs went on striking after one order");
                    legs.discard();
                    done(helper);
                });
            });
        });
    }

    /** The pig stepping on the portal is swallowed by the void, chokes, and is put back beside it; the caster is slowed meanwhile. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "alchemy_portal", timeoutTicks = 160)
    public static void judgementPortalSwallowsAndPutsBack(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        JudgementPortalSpell spell = (JudgementPortalSpell) ModSpells.JUDGEMENT_PORTAL.get();
        Vec3 c = at(helper, 5.5, 5.5);
        AlchemyRite portal = spell.place(helper.getLevel(), 1, w, SpellUtilGround.ground(helper, c), new Vec3(0, 1, 0));
        Pig pig = pig(helper, 5.5, 5.5);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(AlchemyPrices.inVoid(pig), "the pig was not swallowed");
            helper.assertTrue(pig.getY() > helper.getLevel().getMaxBuildHeight(), "the pig is not out of the world (y " + pig.getY() + ")");
            helper.assertTrue(w.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && w.hasEffect(MobEffects.DIG_SLOWDOWN), "the open portal does not weigh on its caster");
            helper.runAfterDelay(AlchemyRite.VOID_TIME + 5, () -> {
                helper.assertTrue(!AlchemyPrices.inVoid(pig), "the void did not let the pig go");
                double d = Math.hypot(pig.getX() - portal.getX(), pig.getZ() - portal.getZ());
                helper.assertTrue(d > AlchemyRite.PORTAL_R && d < AlchemyRite.PORTAL_R + 2 && Math.abs(pig.getY() - portal.getY()) < 2,
                        "the pig was not put back beside the portal (" + d + ", y " + pig.getY() + ")");
                helper.assertTrue(hurt(pig), "the pig did not choke in the void");
                helper.assertTrue(!pig.isNoGravity(), "the pig was left without gravity");
                portal.discard();
                done(helper);
            });
        });
    }

    /** Its caster stepping in is cleansed; crouching, the portal bursts at the pig near without breaking a block. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "alchemy_portal_use", timeoutTicks = 100)
    public static void judgementPortalCleansesOrBursts(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        w.addEffect(new MobEffectInstance(MobEffects.POISON, 400, 0));
        JudgementPortalSpell spell = (JudgementPortalSpell) ModSpells.JUDGEMENT_PORTAL.get();
        AlchemyRite first = spell.place(helper.getLevel(), 1, w, w.position(), new Vec3(0, 1, 0));
        helper.runAfterDelay(AlchemyRite.PORTAL_GRACE + 2, () -> {
            helper.assertTrue(!first.isAlive(), "the portal did not close under its caster");
            helper.assertTrue(!w.hasEffect(MobEffects.POISON), "the caster was not cleansed");
            Pig pig = pig(helper, 7.5, 4.5);
            BlockPos under = BlockPos.containing(w.position()).below();
            BlockState before = helper.getLevel().getBlockState(under);
            w.setShiftKeyDown(true);
            AlchemyRite second = spell.place(helper.getLevel(), 1, w, w.position(), new Vec3(0, 1, 0));
            helper.runAfterDelay(AlchemyRite.PORTAL_GRACE + 2, () -> {
                helper.assertTrue(!second.isAlive(), "the portal did not burst");
                helper.assertTrue(hurt(pig), "the burst did not strike the pig");
                helper.assertTrue(helper.getLevel().getBlockState(under).equals(before), "the burst broke a block");
                w.setShiftKeyDown(false);
                done(helper);
            });
        });
    }

    /** The stone paralyses and poisons the pig it strikes, until its caster has taken enough blows; its caster pays. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "alchemy_stone", timeoutTicks = 80)
    public static void philosophersStoneHoldsUntilBlows(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 4.5);
        Pig pig = pig(helper, 6.5, 4.5);
        // Who strikes the caster (the pig held cannot: paralysed, its blows are stopped)
        Pig foe = pig(helper, 1.5, 8.5);
        PhilosophersStoneSpell spell = (PhilosophersStoneSpell) ModSpells.PHILOSOPHERS_STONE.get();
        Vec3 from = w.getEyePosition().add(0, -.2, 0);
        Vec3 dir = pig.position().add(0, pig.getBbHeight() * .5, 0).subtract(from).normalize();
        spell.throwStone(helper.getLevel(), 1, w, dir);
        helper.assertTrue(w.hasEffect(ModEffects.STONE_PRICE), "the caster did not pay");
        helper.runAfterDelay(16, () -> {
            AlchemyRite hold = null;
            for (AlchemyRite r : helper.getLevel().getEntitiesOfClass(AlchemyRite.class, pig.getBoundingBox().inflate(3),
                    r -> r.getKind() == AlchemyRite.Kind.HOLD && r.target() == pig)) {
                hold = r;
            }
            helper.assertTrue(hold != null, "the stone did not hold the pig");
            helper.assertTrue(pig.hasEffect(ModEffects.PARALYSED) && pig.hasEffect(MobEffects.POISON), "the pig is not paralysed and poisoned");
            AlchemyRite held = hold;
            for (int i = 0; i < AlchemyRite.holdBlows(1); i++) {
                w.invulnerableTime = 0;
                w.hurt(helper.getLevel().damageSources().mobAttack(foe), 1);
            }
            helper.runAfterDelay(3, () -> {
                helper.assertTrue(!held.isAlive(), "the hold did not break after " + AlchemyRite.holdBlows(1) + " blows on its caster");
                w.removeEffect(ModEffects.STONE_PRICE);
                done(helper);
            });
        });
    }

    /** The ground at a place of the test (a portal lies on it). */
    private static final class SpellUtilGround {
        static Vec3 ground(GameTestHelper helper, Vec3 at) {
            return com.waylays.arcanes.spells.SpellUtil.groundAt(helper.getLevel(), at, 3, 1).add(0, .02, 0);
        }
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "alchemy_wide_dome", timeoutTicks = 80)
    public static void wideMarksRaiseAWideDome(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        Vec3 under = ArcaneDomeSpell.spot(helper.getLevel(), w);
        helper.assertTrue(Math.hypot(under.x - w.getX(), under.z - w.getZ()) < .01 && Math.abs(under.y - w.getY()) < 1.5,
                "a mark is not laid where its caster stands (" + under + " for " + w.position() + ")");
        ArcaneDomeSpell spell = (ArcaneDomeSpell) ModSpells.ARCANE_DOME.get();
        Vec3 c = at(helper, 4.5, 4.5);
        // The chunks the far marks stand in, kept loaded (a mark in an unloaded chunk is not found)
        var forced = GameTestSetup.forceChunksAround(helper, 3);
        helper.runAfterDelay(10, () -> {
            int need = ArcanesConfig.domeMarks();
            AlchemyRite dome = null;
            for (int k = 0; k < need; k++) {
                double a = k * Math.PI * 2 / need;
                dome = spell.lay(helper.getLevel(), 1, w, c.add(Math.cos(a) * 34, 0, Math.sin(a) * 34));
            }
            float size = dome == null ? 0 : dome.getSize();
            if (dome != null) {
                dome.discard();
            }
            for (var chunk : forced) {
                helper.getLevel().setChunkForced(chunk.x, chunk.z, false);
            }
            helper.assertTrue(size > 34, "marks 68 blocks apart raised too small a dome: " + size);
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }
}
