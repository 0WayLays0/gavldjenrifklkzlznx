package com.waylays.arcanes.gametest;

import com.waylays.arcanes.entity.terra.LandScene;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.terra.TerraScene;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.terra.ColossusStrideSpell;
import com.waylays.arcanes.spells.terra.GraniteBastionSpell;
import com.waylays.arcanes.spells.terra.ObsidianDanceSpell;
import com.waylays.arcanes.spells.terra.SchistLanceSpell;
import com.waylays.arcanes.spells.terra.SeismicStrikeSpell;
import com.waylays.arcanes.spells.terra.TelluricPrisonSpell;
import com.waylays.arcanes.spells.terra.TitanJudgmentSpell;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.List;

/**
 * Server-side checks run by CI for Earth and Stone: thirteen spells, all of the school; the wave hurts whoever it runs under
 * and grows weaker as it goes; the bastion's layers need rock, and add up; the lance goes through glass, and breaks into
 * seven; the cage holds its foe, then lets them go; the shards strike who they are sent to, the blade what is before the
 * caster; the colossus hits harder and takes root; the titan's hand strikes harder over rock, and spends its caster; one under the
 * ground is out of reach, and bursts out; the piece torn out is thrown; sand swallows; a statue breaks at a blow; boulders
 * bowl over; the pillar throws up. Pigs stand in for foes.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class TerraGameTests {
    private TerraGameTests() {}

    private static Witch caster(GameTestHelper helper, double x, double z) {
        Witch w = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(x, 2, z));
        w.setYRot(0);
        w.setYHeadRot(0);
        w.setXRot(0);
        return w;
    }

    /** One that lives through any blow, and shows how much it took. */
    private static Pig pig(GameTestHelper helper, double x, double z) {
        Pig p = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(x, 2, z));
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
        p.setHealth(400);
        return p;
    }

    private static float lost(LivingEntity e) {
        return e.getMaxHealth() - e.getHealth();
    }

    private static void done(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void earthHasThirteenSpells(GameTestHelper helper) {
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            if (SpellRegistry.getSpell(entry.getId()).getSchoolType() == ModSchools.TERRA.get()) {
                count++;
            }
        }
        helper.assertTrue(count == 13, "expected 13 Earth and Stone spells, found " + count);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "terra_strike", timeoutTicks = 80)
    public static void waveWeakensAsItRuns(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1);
        Pig near = pig(helper, 4.5, 3), far = pig(helper, 4.5, 7.5);
        // Thrown into the air, they come down softly: only the wave is counted
        near.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200));
        far.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200));
        SeismicStrikeSpell.strike(helper.getLevel(), w, ModSpells.SEISMIC_STRIKE.get(), 1, 10);
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(lost(near) > 0 && lost(far) > 0, "the wave did not hurt both pigs: " + lost(near) + ", " + lost(far));
            helper.assertTrue(lost(near) > lost(far) + .5f, "the wave is not weaker further on: " + lost(near) + ", then " + lost(far));
            helper.assertTrue(lost(w) == 0, "the wave hurt its own caster");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "terra_bastion", timeoutTicks = 100)
    public static void bastionGrowsFromRock(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        for (int x = 0; x < 9; x++) {
            for (int y = 2; y < 5; y++) {
                helper.setBlock(new BlockPos(x, y, 8), Blocks.GRANITE);
            }
        }
        Witch w = caster(helper, 4.5, 5.5);
        double armor = w.getAttributeValue(Attributes.ARMOR), speed = w.getAttributeValue(Attributes.MOVEMENT_SPEED);
        TerraScene s = GraniteBastionSpell.wear(helper.getLevel(), w, ModSpells.GRANITE_BASTION.get(), 1, 1);
        helper.runAtTickTime(6, () -> {
            helper.assertTrue(w.getAttributeValue(Attributes.ARMOR) >= armor + 6, "the first layer is no armour");
            helper.assertTrue(s.absorb(), "no second layer, with rock about");
        });
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(s.state() == 2 && w.getAttributeValue(Attributes.ARMOR) >= armor + 12, "the second layer adds no armour");
            helper.assertTrue(w.getAttributeValue(Attributes.MOVEMENT_SPEED) < speed * .9, "the granite weighs nothing");
            s.sentAway();
        });
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(!w.hasEffect(ModEffects.GRANITE_BASTION) && s.isRemoved(), "the granite did not fall off");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "terra_lance", timeoutTicks = 100)
    public static void lanceGoesThroughGlass(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        for (int x = 0; x < 9; x++) {
            for (int y = 2; y < 6; y++) {
                helper.setBlock(new BlockPos(x, y, 4), Blocks.GLASS);
            }
        }
        Witch w = caster(helper, 4.5, .5);
        // One as tall as the witch's own eyes: she looks straight ahead (the game levels a creature's head every tick)
        IronGolem p = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new Vec3(4.5, 2, 7));
        SchistLanceSpell.raise(helper.getLevel(), w, ModSpells.SCHIST_LANCE.get(), 1, 12);
        helper.runAtTickTime(TerraScene.LANCE_FORM + 25, () -> {
            helper.assertTrue(lost(p) > 0, "the lance did not go through the glass to the golem");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "terra_lance_broken", timeoutTicks = 60)
    public static void lanceBreaksIntoSeven(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        TerraScene lance = SchistLanceSpell.raise(helper.getLevel(), w, ModSpells.SCHIST_LANCE.get(), 1, 12);
        helper.runAtTickTime(6, () -> {
            helper.assertTrue(lance.shatter(w), "the lance would not break");
            int n = helper.getLevel().getEntitiesOfClass(TerraScene.class, w.getBoundingBox().inflate(8), s -> s.getKind() == TerraScene.Kind.SHARD).size();
            helper.assertTrue(n == TerraScene.PIECES, "the lance broke into " + n);
            helper.assertTrue(!lance.shatter(w), "it broke twice");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "terra_prison", timeoutTicks = 200)
    public static void cageHoldsThenLetsGo(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 5.5, 5.5);
        Vec3 at = p.position();
        TerraScene s = TelluricPrisonSpell.shut(helper.getLevel(), w, ModSpells.TELLURIC_PRISON.get(), 1, at, List.of(p), false, 6);
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(lost(p) > 0, "the pillars did not hurt the pig");
            helper.assertTrue(p.hasEffect(ModEffects.STONE_HELD), "the pig is not held");
            p.teleportTo(at.x + 3, at.y, at.z);
        });
        helper.runAtTickTime(30, () -> helper.assertTrue(p.position().distanceTo(at) < 1.6, "the pig got out of the cage: " + p.position().distanceTo(at)));
        helper.runAtTickTime(TelluricPrisonSpell.cage(1) + 10, () -> {
            helper.assertTrue(s.isRemoved() && !p.hasEffect(ModEffects.STONE_HELD), "the cage did not let go");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "terra_dance", timeoutTicks = 120)
    public static void shardsStrikeThenJoin(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 2);
        Pig p = pig(helper, 4.5, 6);
        TerraScene s = ObsidianDanceSpell.raise(helper.getLevel(), w, ModSpells.OBSIDIAN_DANCE.get(), 1, 10);
        helper.runAtTickTime(5, () -> helper.assertTrue(s.command(w, false), "the shards found no one to go to"));
        float[] after = new float[1];
        helper.runAtTickTime(50, () -> {
            after[0] = lost(p);
            helper.assertTrue(after[0] > 0, "the shards did not hurt the pig");
            helper.assertTrue(s.freeShards() == TerraScene.SHARDS, "the shards did not come back");
            helper.assertTrue(s.command(w, true), "the shards would not join");
        });
        helper.runAtTickTime(75, () -> {
            helper.assertTrue(lost(p) > after[0], "the blade did not hurt the pig before it");
            helper.assertTrue(lost(w) == 0, "the obsidian hurt its own caster");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "terra_stride", timeoutTicks = 120)
    public static void colossusTakesRoot(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        Pig p = pig(helper, 6.5, 4.5);
        TerraScene s = ColossusStrideSpell.toggle(helper.getLevel(), w, ModSpells.COLOSSUS_STRIDE.get(), 1, 6);
        helper.assertTrue(s != null, "the stone did not come");
        helper.runAtTickTime(75, () -> {
            helper.assertTrue(w.hasEffect(ModEffects.COLOSSUS), "the caster has no colossus's strength");
            helper.assertTrue(s.state() == TerraScene.ANCHORS, "standing still did not root the caster: " + s.state());
            helper.assertTrue(w.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= .99, "rooted, the caster can still be pushed");
            s.stomp(w, 3);
            helper.assertTrue(lost(p) > 0, "the ground did not shake under the pig");
            helper.assertTrue(ColossusStrideSpell.toggle(helper.getLevel(), w, ModSpells.COLOSSUS_STRIDE.get(), 1, 6) == null, "a second cast did not end it");
        });
        helper.runAtTickTime(100, () -> {
            helper.assertTrue(!w.hasEffect(ModEffects.COLOSSUS) && !w.hasEffect(ModEffects.ANCHORED), "the stone did not fall off");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "terra_titan", timeoutTicks = 200)
    public static void titanFallsAndSpendsItsCaster(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, .5, .5);
        Pig p = pig(helper, 6.5, 6.5);
        helper.assertTrue(TitanJudgmentSpell.share(1) > TitanJudgmentSpell.share(0) + .5f, "rock gives the hand no more strength");
        TitanJudgmentSpell.summon(helper.getLevel(), w, ModSpells.TITAN_JUDGMENT.get(), 1, p.position(), 20);
        float[] risen = new float[1];
        helper.runAtTickTime(TerraScene.SLAM - 5, () -> {
            risen[0] = lost(p);
            helper.assertTrue(!w.hasEffect(ModEffects.TELLURIC_FATIGUE), "the caster is spent before the blow");
        });
        helper.runAtTickTime(TerraScene.SLAM + 5, () -> {
            helper.assertTrue(lost(p) > risen[0] + 5, "the hand did not strike the pig: " + risen[0] + ", then " + lost(p));
            helper.assertTrue(w.hasEffect(ModEffects.TELLURIC_FATIGUE), "the caster is not spent");
            helper.assertTrue(lost(w) == 0, "the hand struck its own caster");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "terra_burrow", timeoutTicks = 90)
    public static void underTheGroundThenOut(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.DIRT);
            }
        }
        Witch w = caster(helper, 4.5, 4.5);
        Pig p = pig(helper, 6, 4.5);
        LandScene s = LandScene.burrow(helper.getLevel(), w, ModSpells.BURROW.get(), 1, 60, 5);
        helper.runAtTickTime(8, () -> {
            helper.assertTrue(LandScene.on(w, LandScene.Kind.BURROW) == s, "the witch is not under the ground");
            helper.assertTrue(!w.hurt(helper.getLevel().damageSources().mobAttack(p), 5), "she was struck under the ground");
            s.erupt(w);
        });
        helper.runAtTickTime(12, () -> {
            helper.assertTrue(s.isRemoved() && lost(p) > 0, "she burst out under no one");
            helper.assertTrue(lost(w) == 0, "she hurt herself");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "terra_uproot", timeoutTicks = 100)
    public static void tornOutThenThrown(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.DIRT);
            }
        }
        Witch w = caster(helper, 4.5, 1.5);
        IronGolem g = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new Vec3(4.5, 2, 7));
        LandScene s = LandScene.uproot(helper.getLevel(), w, ModSpells.UPROOT.get(), 1, 10);
        helper.runAtTickTime(4, () -> helper.assertTrue(!s.hurl(w), "thrown before it was torn out"));
        helper.runAtTickTime(LandScene.TEAR + 6, () -> {
            helper.assertBlockPresent(Blocks.DIRT, new BlockPos(4, 1, 4));
            helper.assertTrue(s.hurl(w), "it cannot be thrown");
        });
        helper.runAtTickTime(LandScene.TEAR + 40, () -> {
            helper.assertTrue(lost(g) > 0 && s.state() == 2, "it did not go to pieces on the golem: " + s.state());
            helper.assertTrue(lost(w) == 0, "it hurt who threw it");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "terra_quicksand", timeoutTicks = 160)
    public static void sandSwallows(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.DIRT);
            }
        }
        Witch w = caster(helper, .8, .8);
        Pig p = pig(helper, 5.5, 5.5);
        LandScene s = LandScene.quicksand(helper.getLevel(), w, ModSpells.QUICKSAND.get(), 1, p.position(), 3, 110, 6);
        helper.runAtTickTime(100, () -> {
            helper.assertTrue(s.sunk(p, 0) > p.getBbHeight() * .5, "the pig has not sunk: " + s.sunk(p, 0));
            helper.assertTrue(p.hasEffect(ModEffects.STONE_HELD) && lost(p) > 0, "the pig is not held, or not hurt: " + lost(p));
            helper.assertTrue(s.sunk(w, 0) == 0, "the caster sinks");
        });
        helper.runAtTickTime(110 + LandScene.GOES + 6, () -> {
            helper.assertTrue(s.isRemoved() && !p.hasEffect(ModEffects.STONE_HELD), "the sand did not let go");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "terra_petrify", timeoutTicks = 120)
    public static void statueBreaksAtABlow(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 4.5, 4.5);
        LandScene s = LandScene.petrify(helper.getLevel(), w, ModSpells.PETRIFY.get(), 1, p, 80, 4);
        float[] before = new float[1];
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(p.hasEffect(ModEffects.STONE_HELD) && s.brittle(), "the pig is not a statue");
            before[0] = lost(p);
            p.invulnerableTime = 0;
            p.hurt(helper.getLevel().damageSources().mobAttack(w), 8);
            helper.assertTrue(lost(p) - before[0] > 12, "the blow that broke the stone was worth no more: " + (lost(p) - before[0]));
            helper.assertTrue(s.state() == 1, "the stone did not break");
        });
        helper.runAtTickTime(50, () -> {
            helper.assertTrue(!p.hasEffect(ModEffects.STONE_HELD), "the pig is still held");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "terra_rockslide", timeoutTicks = 100)
    public static void bouldersBowlOver(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, .8);
        Pig p = pig(helper, 4.2, 5);
        LandScene s = LandScene.rockslide(helper.getLevel(), w, ModSpells.ROCKSLIDE.get(), 1, 7, 8);
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(lost(p) > 0, "no boulder struck the pig");
            helper.assertTrue(lost(w) == 0, "a boulder struck the witch");
        });
        helper.runAtTickTime(70, () -> {
            helper.assertTrue(s.isRemoved(), "the boulders still roll");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "terra_pillar", timeoutTicks = 90)
    public static void pillarThrowsUp(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 5.5, 5.5);
        double ground = p.getY(), own = w.getY();
        LandScene.pillar(helper.getLevel(), w, ModSpells.RISING_PILLAR.get(), 1, p.position(), p, 5);
        helper.runAtTickTime(LandScene.SHOT + 8, () -> {
            helper.assertTrue(lost(p) > 0 && p.getY() > ground + 2, "the pillar did not throw the pig up: " + (p.getY() - ground));
            LandScene.pillar(helper.getLevel(), w, ModSpells.RISING_PILLAR.get(), 1, w.position(), w, 5);
        });
        helper.runAtTickTime(LandScene.SHOT * 2 + 16, () -> {
            helper.assertTrue(w.getY() > own + 2 && lost(w) == 0, "the pillar did not carry its caster up, or hurt her: " + (w.getY() - own));
            done(helper);
        });
    }
}
