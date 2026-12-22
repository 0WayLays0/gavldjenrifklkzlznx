package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.magnet.MagnetScene;
import com.waylays.arcanes.entity.magnet.Metallic;
import com.waylays.arcanes.registry.ModBlocks;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.registry.ModSpells;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Server-side checks run by CI for Magnetomancy: eight spells, all of the school; what is metal and what is not; the pull
 * brings iron and one in iron, and leaves a pig alone; the push sends an arrow back; the orbit takes up real things, strikes,
 * and gives them back; splinters strike going and coming; the armour goes on, then off with a blow; chains hold and haul; the
 * wall is laid, thrown, and leaves no block; and one can fly, then no more.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class MagnetGameTests {
    private MagnetGameTests() {}

    /** Looks along +Z, level. */
    private static Witch caster(GameTestHelper helper, double x, double z) {
        Witch w = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(x, 2, z));
        w.setYRot(0);
        w.setYHeadRot(0);
        w.yBodyRot = 0;
        w.setXRot(0);
        return w;
    }

    private static Pig pig(GameTestHelper helper, double x, double z) {
        return helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(x, 2, z));
    }

    /** One in iron from head to foot, who takes a good many blows. */
    private static Husk knight(GameTestHelper helper, double x, double z) {
        Husk h = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(x, 2, z));
        h.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        h.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        h.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        h.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        h.setHealth(100);
        return h;
    }

    private static ItemEntity drop(GameTestHelper helper, Item item, double x, double z) {
        Vec3 at = helper.absoluteVec(new Vec3(x, 2.1, z));
        ItemEntity e = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, new ItemStack(item), 0, 0, 0);
        helper.getLevel().addFreshEntity(e);
        return e;
    }

    private static boolean hurt(LivingEntity e) {
        return !e.isAlive() || e.getHealth() < e.getMaxHealth();
    }

    /** Dropped things too: iron another test left here would come to the magnet. */
    private static void clear(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(16)).forEach(ItemEntity::discard);
    }

    private static void done(GameTestHelper helper) {
        clear(helper);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void magnetHasEightSpells(GameTestHelper helper) {
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            if (SpellRegistry.getSpell(entry.getId()).getSchoolType() == ModSchools.MAGNET.get()) {
                count++;
            }
        }
        helper.assertTrue(count == 8, "expected 8 Magnetomancy spells, found " + count);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "magnet_metal")
    public static void metalIsToldFromTheRest(GameTestHelper helper) {
        clear(helper);
        for (Item item : new Item[]{Items.IRON_INGOT, Items.IRON_SWORD, Items.GOLDEN_HELMET, Items.CHAINMAIL_BOOTS, Items.NETHERITE_AXE, Items.CHAIN, Items.ANVIL, Items.COPPER_INGOT}) {
            helper.assertTrue(Metallic.is(new ItemStack(item)), item + " is not taken for metal");
        }
        for (Item item : new Item[]{Items.DIAMOND_SWORD, Items.LEATHER_BOOTS, Items.STICK, Items.STONE_AXE, Items.APPLE}) {
            helper.assertTrue(!Metallic.is(new ItemStack(item)), item + " is taken for metal");
        }
        Pig pig = pig(helper, 2.5, 2.5);
        helper.assertTrue(Metallic.share(pig) == 0, "a pig has metal on it");
        helper.assertTrue(Metallic.share(knight(helper, 6.5, 6.5)) > .7f, "one in iron from head to foot counts for little");
        helper.assertTrue(Metallic.share(helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new Vec3(4.5, 2, 6.5))) == 1, "an iron golem is not all iron");
        done(helper);
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "magnet_pull", timeoutTicks = 100)
    public static void pullBringsMetalAndNothingElse(GameTestHelper helper) {
        clear(helper);
        Witch w = caster(helper, 4.5, 1.5);
        Husk knight = knight(helper, 4.5, 7.5);
        Pig pig = pig(helper, 1.5, 6.5);
        ItemEntity iron = drop(helper, Items.IRON_INGOT, 7.5, 6.5), apple = drop(helper, Items.APPLE, 7.5, 4.5);
        double pigWas = pig.distanceTo(w), appleWas = apple.distanceTo(w);
        MagnetScene.pull(helper.getLevel(), w, ModSpells.MAGNETIC_PULL.get(), 1, 6);
        helper.runAtTickTime(32, () -> {
            helper.assertTrue(knight.distanceTo(w) < 4, "the one in iron is still " + knight.distanceTo(w) + " away");
            helper.assertTrue(hurt(knight), "the one dragged in was not hurt");
            helper.assertTrue(iron.isRemoved() || iron.distanceTo(w) < 3, "the iron did not come");
            helper.assertTrue(Math.abs(pig.distanceTo(w) - pigWas) < 1, "the pig was moved");
            helper.assertTrue(Math.abs(apple.distanceTo(w) - appleWas) < .6, "the apple was moved");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "magnet_push", timeoutTicks = 60)
    public static void pushThrowsMetalAndTurnsArrowsBack(GameTestHelper helper) {
        clear(helper);
        Witch w = caster(helper, 4.5, 1.5);
        Husk knight = knight(helper, 4.5, 4.5);
        Pig pig = pig(helper, 6.5, 4.5);
        Arrow arrow = new Arrow(EntityType.ARROW, helper.getLevel());
        arrow.setNoGravity(true);
        arrow.setPos(helper.absoluteVec(new Vec3(3.0, 3.6, 7)));
        arrow.setDeltaMovement(0, 0, -.4);
        helper.getLevel().addFreshEntity(arrow);
        MagnetScene.push(helper.getLevel(), w, ModSpells.REPULSION.get(), 1, 6);
        helper.runAtTickTime(6, () -> {
            helper.assertTrue(arrow.getDeltaMovement().z > 0, "the arrow was not turned back: " + arrow.getDeltaMovement());
            helper.assertTrue(arrow.getOwner() == w, "the arrow is not the caster's now");
        });
        helper.runAtTickTime(10, () -> {
            helper.assertTrue(hurt(knight), "the one in iron was not hurt");
            helper.assertTrue(knight.distanceTo(w) > 4.5, "the one in iron was not thrown away");
            helper.assertTrue(!hurt(pig), "the pig was hurt");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "magnet_orbit", timeoutTicks = 160)
    public static void orbitTakesStrikesAndGivesBack(GameTestHelper helper) {
        clear(helper);
        Witch w = caster(helper, 4.5, 2.5);
        ItemEntity sword = drop(helper, Items.IRON_SWORD, 6.5, 2.5);
        Pig far = pig(helper, 4.5, 7.5);
        MagnetScene orbit = MagnetScene.orbit(helper.getLevel(), w, ModSpells.IRON_ORBIT.get(), 1, 70, 6);
        helper.assertTrue(sword.isRemoved(), "the sword is still on the ground");
        helper.assertTrue(orbit.orbiting(0).is(Items.IRON_SWORD), "the sword is not in orbit");
        helper.assertTrue(orbit.orbiting(1).isEmpty(), "there is more in orbit than was on the ground");
        helper.runAtTickTime(25, () -> {
            helper.assertTrue(!hurt(far), "one out of reach was struck");
            helper.assertTrue(MagnetScene.of(w, MagnetScene.Kind.ORBIT) == orbit, "the orbit cannot be found again");
            helper.assertTrue(orbit.hurl(MagnetScene.heart(far, 1)), "it was not sent");
            helper.assertTrue(!orbit.hurl(MagnetScene.heart(far, 1)), "it was sent twice at once");
        });
        helper.runAtTickTime(25 + MagnetScene.ORBIT_THERE, () -> {
            helper.assertTrue(hurt(far), "the one it was sent at was not struck");
            helper.assertTrue(!far.isAlive() || far.hasEffect(ModEffects.MAGNETIZED), "the one struck is not magnetized");
        });
        helper.runAtTickTime(78, () -> {
            helper.assertTrue(orbit.isRemoved(), "the orbit did not end");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, w.getBoundingBox().inflate(6), i -> i.getItem().is(Items.IRON_SWORD)).size() == 1,
                    "the sword was not given back, or more than once");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "magnet_shrapnel", timeoutTicks = 80)
    public static void splintersStrikeGoingAndComing(GameTestHelper helper) {
        clear(helper);
        Witch w = caster(helper, 4.5, 1.5);
        Husk foe = knight(helper, 4.5, 5.5);
        MagnetScene shards = MagnetScene.shrapnel(helper.getLevel(), w, ModSpells.SHRAPNEL.get(), 1, new Vec3(0, -.05, 1).normalize(), 8);
        float[] left = new float[1];
        helper.runAtTickTime(16, () -> {
            helper.assertTrue(hurt(foe), "the splinters did not hurt the one before them");
            helper.assertTrue(foe.hasEffect(ModEffects.MAGNETIZED), "the one struck is not magnetized");
            left[0] = foe.getHealth();
            helper.assertTrue(shards.recall(), "the splinters were not called back");
            helper.assertTrue(!shards.recall(), "the splinters were called back twice");
        });
        helper.runAtTickTime(46, () -> {
            helper.assertTrue(foe.getHealth() < left[0], "the splinters did not strike on their way back");
            helper.assertTrue(!hurt(w), "the caster was struck by their own splinters");
            helper.assertTrue(shards.isRemoved(), "the splinters are still there");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "magnet_armor", timeoutTicks = 80)
    public static void armourGoesOnThenFliesOff(GameTestHelper helper) {
        clear(helper);
        Witch w = caster(helper, 4.5, 3.5);
        Pig near = pig(helper, 4.5, 6.5);
        double bare = w.getAttributeValue(Attributes.ARMOR);
        MagnetScene armor = MagnetScene.armor(helper.getLevel(), w, ModSpells.IRON_ASSEMBLY.get(), 1, 400, 4);
        helper.runAtTickTime(MagnetScene.ARMOR_LAYERS[2] + 3, () -> {
            helper.assertTrue(Math.abs(w.getAttributeValue(Attributes.ARMOR) - bare - MagnetScene.worth(1)) < .6, "the armour gives " + (w.getAttributeValue(Attributes.ARMOR) - bare));
            helper.assertTrue(!hurt(near), "the armour hurt someone by coming together");
            helper.assertTrue(armor.burst(), "the plates were not sent off");
            helper.assertTrue(w.getAttributeValue(Attributes.ARMOR) == bare, "something of the armour stayed");
            helper.assertTrue(hurt(near), "the plates sent off hurt no one");
        });
        helper.runAtTickTime(MagnetScene.ARMOR_LAYERS[2] + 3 + MagnetScene.ARMOR_BURST + 4, () -> {
            helper.assertTrue(armor.isRemoved(), "the armour is still there");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "magnet_chains", timeoutTicks = 80)
    public static void chainsHoldThenHaul(GameTestHelper helper) {
        clear(helper);
        Witch w = caster(helper, 4.5, 1.5);
        Husk foe = knight(helper, 4.5, 7.0);
        MagnetScene chains = MagnetScene.chains(helper.getLevel(), w, ModSpells.MAGNETIC_CHAINS.get(), 1, foe, 100, 6);
        float[] left = new float[1];
        helper.runAtTickTime(MagnetScene.CHAINS_CLOSE + 4, () -> {
            helper.assertTrue(hurt(foe), "the chains closing did not hurt");
            helper.assertTrue(foe.hasEffect(ModEffects.IRON_BOUND), "the one chained is not held");
            helper.assertTrue(foe.getAttributeValue(Attributes.MOVEMENT_SPEED) < .02, "the one chained can walk: " + foe.getAttributeValue(Attributes.MOVEMENT_SPEED));
            left[0] = foe.getHealth();
            helper.assertTrue(chains.haul(), "the chains were not drawn");
        });
        helper.runAtTickTime(MagnetScene.CHAINS_CLOSE + 4 + MagnetScene.CHAINS_HAUL + 4, () -> {
            helper.assertTrue(foe.getHealth() < left[0], "the hauling did not hurt");
            helper.assertTrue(foe.distanceTo(w) < 4, "the one hauled is still " + foe.distanceTo(w) + " away");
            helper.assertTrue(chains.isRemoved() && !foe.hasEffect(ModEffects.IRON_BOUND), "the chains still hold");
            done(helper);
        });
    }

    private static int plating(GameTestHelper helper) {
        int n = 0;
        for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(-4, 0, -4)), helper.absolutePos(new BlockPos(13, 9, 13)))) {
            n += helper.getLevel().getBlockState(pos).is(ModBlocks.IRON_PLATING.get()) ? 1 : 0;
        }
        return n;
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "magnet_wall", timeoutTicks = 100)
    public static void wallStandsThenIsThrown(GameTestHelper helper) {
        clear(helper);
        Witch w = caster(helper, 4.5, 1.5);
        Pig foe = pig(helper, 4.5, 6.5);
        MagnetScene wall = MagnetScene.wall(helper.getLevel(), w, ModSpells.IRON_WALL.get(), 1, helper.absoluteVec(new Vec3(4.5, 2, 4.5)), 300, 5);
        int all = MagnetScene.wallWidth(1) * MagnetScene.wallHeight(1);
        helper.runAtTickTime((int) MagnetScene.lands(all) + 3, () -> {
            helper.assertTrue(wall.standing() == all && plating(helper) == all, "the wall has " + plating(helper) + " plates of " + all);
            helper.assertTrue(!hurt(foe), "the wall hurt someone by rising");
            helper.assertTrue(wall.throwWall(), "the wall was not thrown");
            helper.assertTrue(plating(helper) == 0, "blocks of the wall stayed behind");
        });
        helper.runAtTickTime((int) MagnetScene.lands(all) + 30, () -> {
            helper.assertTrue(hurt(foe), "the wall thrown hurt no one");
            helper.assertTrue(wall.isRemoved(), "the wall is still there");
            done(helper);
        });
    }

    /** A wall no one throws goes by itself, and all that was laid with it. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "magnet_wall_end", timeoutTicks = 100)
    public static void wallLeavesNothing(GameTestHelper helper) {
        clear(helper);
        Witch w = caster(helper, 4.5, 1.5);
        MagnetScene.wall(helper.getLevel(), w, ModSpells.IRON_WALL.get(), 1, helper.absoluteVec(new Vec3(4.5, 2, 4.5)), 30, 5);
        helper.runAtTickTime(25, () -> helper.assertTrue(plating(helper) > 0, "no wall rose"));
        helper.runAtTickTime(36, () -> {
            helper.assertTrue(plating(helper) == 0, "blocks of the wall stayed behind");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "magnet_flight")
    public static void flightIsGivenAndTakenBack(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(!player.mayFly(), "a player in survival may fly already");
        MagnetScene.fly(player, true);
        helper.assertTrue(player.mayFly() && player.getAbilities().flying, "the player does not fly");
        MagnetScene.fly(player, false);
        helper.assertTrue(!player.mayFly() && !player.getAbilities().flying, "the player still flies");
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "magnet_thrust", timeoutTicks = 60)
    public static void thrustThrowsWhereOneLooks(GameTestHelper helper) {
        clear(helper);
        Witch w = caster(helper, 4.5, 1.5);
        MagnetScene flight = MagnetScene.flight(helper.getLevel(), w, ModSpells.MAGNETIC_FLIGHT.get(), 1, 20);
        helper.runAtTickTime(8, () -> {
            helper.assertTrue(flight.thrust(), "no thrust");
            helper.assertTrue(w.getDeltaMovement().z > 1.5, "the caster was not thrown ahead: " + w.getDeltaMovement());
            helper.assertTrue(flight.acts() == 1, "the thrust was not counted");
            w.setDeltaMovement(Vec3.ZERO);
        });
        helper.runAtTickTime(45, () -> {
            helper.assertTrue(flight.isRemoved(), "the flight did not end");
            done(helper);
        });
    }
}
