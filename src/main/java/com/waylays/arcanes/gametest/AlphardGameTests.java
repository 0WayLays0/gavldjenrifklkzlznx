package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.alphard.AberrantBeast;
import com.waylays.arcanes.entity.alphard.AlphardEvents;
import com.waylays.arcanes.entity.alphard.AlphardHeart;
import com.waylays.arcanes.entity.alphard.AlphardScene;
import com.waylays.arcanes.entity.alphard.ParasiteLimb;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.alphard.AberrantCarapaceSpell;
import com.waylays.arcanes.spells.alphard.ForcedMutationSpell;
import com.waylays.arcanes.spells.alphard.GardenOfAberrationsSpell;
import com.waylays.arcanes.spells.alphard.IncoherentWorldSpell;
import com.waylays.arcanes.spells.alphard.MalleableFleshSpell;
import com.waylays.arcanes.spells.alphard.ReinterpretationSpell;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Server-side checks run by CI for Alphard: ten spells, all of the school; the spine bursting under a foe hurts it; the
 * lance goes through two foes in a row; the flesh holds a foe and lets go once it has been torn at enough; the shell
 * leaves its victim mutated; the carapace takes part of a blow; the garden comes apart once its three hearts are
 * broken; a maw takes who steps in through the wall; each blow Hydra takes shortens the Incoherent World; the bloom
 * hatches its beast; the parasite limb strikes the foe it is set on. Pigs (and a zombie) stand in for foes.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class AlphardGameTests {
    private AlphardGameTests() {}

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

    private static AbstractSpell spell(DeferredHolder<AbstractSpell, AbstractSpell> h) {
        return h.get();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void alphardHasTenSpells(GameTestHelper helper) {
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            AbstractSpell s = SpellRegistry.getSpell(entry.getId());
            if (s.getSchoolType() == ModSchools.ALPHARD.get()) {
                count++;
            }
        }
        helper.assertTrue(count == 10, "expected 10 Alphard spells, found " + count);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "alphard_spine", timeoutTicks = 60)
    public static void spineBurstsUnderAFoe(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 6.5, 6.5);
        AlphardScene.spawn(helper.getLevel(), w, spell(ModSpells.TWISTED_SPINE), 1, AlphardScene.Kind.SPINE, p.position(), new Vec3(0, 1, 0),
                AlphardScene.SPINE_R, AlphardScene.SPINE_DELAY + AlphardScene.SPINE_STAND, 4);
        helper.succeedWhen(() -> {
            helper.assertTrue(hurt(p), "the spine did not hurt the pig over it");
            GameTestSetup.clearLeftovers(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "alphard_spear", timeoutTicks = 60)
    public static void lanceGoesThroughTwoFoes(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, .5);
        Pig a = pig(helper, 4.5, 3.5), b = pig(helper, 4.5, 6.5);
        Vec3 from = helper.absoluteVec(new Vec3(4.5, 2.5, 1.5));
        AlphardScene.spawn(helper.getLevel(), w, spell(ModSpells.TWISTED_SPINE), 3, AlphardScene.Kind.SPEAR, from, new Vec3(0, 0, 1), 1,
                AlphardScene.SPEAR_LIFE, 3);
        helper.succeedWhen(() -> {
            helper.assertTrue(hurt(a), "the lance did not hurt the first pig");
            helper.assertTrue(hurt(b), "the lance did not go through to the second pig");
            GameTestSetup.clearLeftovers(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "alphard_flesh", timeoutTicks = 120)
    public static void fleshHoldsUntilTornFree(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 6.5, 6.5);
        AlphardScene flesh = MalleableFleshSpell.engulf(helper.getLevel(), w, spell(ModSpells.MALLEABLE_FLESH), 1, p, 0);
        int need = MalleableFleshSpell.struggles(1);
        helper.runAtTickTime(4, () -> helper.assertTrue(p.hasEffect(ModEffects.ENGULFED), "the flesh does not hold the pig"));
        // The pig tears at it every third tick (as fast as a struggle counts), after it has taken hold
        for (int k = 0; k < need; k++) {
            helper.runAtTickTime(6 + 3 * k, () -> AlphardEvents.struggle(p));
        }
        helper.runAtTickTime(6 + 3 * need + 2, () -> {
            helper.assertTrue(flesh.isRemoved(), "the flesh did not let go once torn at " + need + " times");
            helper.assertTrue(!p.hasEffect(ModEffects.ENGULFED), "the pig is still held");
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "alphard_shell", timeoutTicks = 120)
    public static void shellLeavesAMutation(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 6.5, 6.5);
        ForcedMutationSpell.shell(helper.getLevel(), w, spell(ModSpells.FORCED_MUTATION), 1, p, 0);
        helper.succeedWhen(() -> {
            helper.assertTrue(p.hasEffect(ModEffects.MUTATION_BLOAT) || p.hasEffect(ModEffects.MUTATION_SHRINK) || p.hasEffect(ModEffects.MUTATION_TWIST),
                    "the pig came out of the shell unchanged");
            helper.assertTrue(!p.hasEffect(ModEffects.ENGULFED), "the shell still holds the pig");
            GameTestSetup.clearLeftovers(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "alphard_carapace", timeoutTicks = 40)
    public static void carapaceTakesPartOfABlow(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Pig p = pig(helper, 4.5, 4.5);
        AberrantCarapaceSpell.cover(helper.getLevel(), p, spell(ModSpells.ABERRANT_CARAPACE), 1, 0);
        helper.runAtTickTime(3, () -> {
            float before = p.getHealth();
            p.hurt(helper.getLevel().damageSources().generic(), 8);
            float lost = before - p.getHealth();
            helper.assertTrue(p.isAlive() && lost > 0 && lost < 6, "the carapace did not take its share of the blow (lost " + lost + " of 8)");
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "alphard_garden", timeoutTicks = 60)
    public static void gardenFallsWithItsHearts(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        AlphardScene garden = GardenOfAberrationsSpell.grow(helper.getLevel(), w, spell(ModSpells.GARDEN_OF_ABERRATIONS), 1, 0);
        helper.runAtTickTime(8, () -> {
            var hearts = helper.getLevel().getEntitiesOfClass(AlphardHeart.class, new AABB(garden.blockPosition()).inflate(16));
            helper.assertTrue(hearts.size() == 3, "expected 3 hearts in the garden, found " + hearts.size());
            helper.assertTrue(garden.isAlive(), "the garden fell with its hearts still beating");
            for (AlphardHeart h : hearts) {
                h.kill();
            }
        });
        helper.runAtTickTime(14, () -> {
            helper.assertTrue(garden.isRemoved(), "the garden stood with its three hearts broken");
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "alphard_maw", timeoutTicks = 60)
    public static void mawTakesThroughTheWall(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        // A wall across the platform at z = 4, two blocks high
        for (int x = 0; x < 9; x++) {
            for (int y = 2; y <= 4; y++) {
                helper.setBlock(new BlockPos(x, y, 4), Blocks.STONE);
            }
        }
        Witch w = caster(helper, 1.5, 1.5);
        BlockPos wall = helper.absolutePos(new BlockPos(4, 2, 4));
        Vec3[] ends = ReinterpretationSpell.through(helper.getLevel(), wall, Direction.NORTH, 5);
        helper.assertTrue(ends != null, "no way found through a wall one block thick");
        AlphardScene.maws(helper.getLevel(), w, spell(ModSpells.REINTERPRETATION), 1, ends[0], new Vec3(0, 0, -1), ends[1], new Vec3(0, 0, 1), 200);
        Pig p = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(4.5, 2, 3.4));
        double wallZ = wall.getZ();
        helper.succeedWhen(() -> {
            helper.assertTrue(p.getZ() > wallZ + 1, "the pig at the maw was not taken through the wall");
            GameTestSetup.clearLeftovers(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "alphard_world", timeoutTicks = 40)
    public static void worldShortensWithEachBlow(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Zombie z = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(4.5, 2, 4.5));
        AlphardScene world = IncoherentWorldSpell.unleash(helper.getLevel(), z, spell(ModSpells.INCOHERENT_WORLD), 1, 0);
        helper.runAtTickTime(3, () -> {
            int before = world.getLife();
            z.hurt(helper.getLevel().damageSources().generic(), 3);
            helper.assertTrue(world.getLife() <= before - 25, "the world did not shorten when its caster was struck (" + before + " -> " + world.getLife() + ")");
            helper.assertTrue(world.half() * 2 == IncoherentWorldSpell.side(1), "the world at level 1 is not " + IncoherentWorldSpell.side(1) + " wide");
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "alphard_bloom", timeoutTicks = 120)
    public static void bloomHatchesItsBeast(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Vec3 at = helper.absoluteVec(new Vec3(5.5, 2, 5.5));
        AlphardScene.spawn(helper.getLevel(), w, spell(ModSpells.MONSTROUS_BLOOM), 1, AlphardScene.Kind.BLOOM, at, new Vec3(0, 1, 0), 600,
                AlphardScene.BLOOM_GROW + 40, 5);
        helper.succeedWhen(() -> {
            var beasts = helper.getLevel().getEntitiesOfClass(AberrantBeast.class, new AABB(BlockPos.containing(at)).inflate(8));
            helper.assertTrue(!beasts.isEmpty(), "the bloom hatched no beast");
            helper.assertTrue(w.getUUID().equals(beasts.get(0).getSummonerUUID()), "the beast is not the caster's");
            GameTestSetup.clearLeftovers(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "alphard_limb", timeoutTicks = 120)
    public static void limbStrikesItsFoe(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Zombie z = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(6.5, 2, 6.5));
        ParasiteLimb limb = ModEntities.PARASITE_LIMB.get().create(helper.getLevel());
        helper.assertTrue(limb != null, "no parasite limb made");
        Vec3 at = helper.absoluteVec(new Vec3(5, 2, 5));
        limb.moveTo(at.x, at.y, at.z, 0, 0);
        limb.setup(w, 200, 20, 4);
        limb.setTarget(z);
        helper.getLevel().addFreshEntity(limb);
        helper.succeedWhen(() -> {
            helper.assertTrue(hurt(z), "the limb did not strike the zombie it was set on");
            GameTestSetup.clearLeftovers(helper);
        });
    }
}
