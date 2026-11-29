package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.compat.epicfight.EfActions;
import com.waylays.arcanes.entity.rings.RingScene;
import com.waylays.arcanes.item.RingChakramItem;
import com.waylays.arcanes.registry.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Server-side checks run by CI for the three Epic Fight weapons, without Epic Fight (the movesets themselves are
 * checked on the Epic Fight server, debug/EfMovesetServerCheck): the weapons are swords with their own damage; a Ring
 * Chakram throws a ring of light and cools down; the Glitch Blade's blink cuts the husk on its way and not the one off
 * it; the Ring Chakrams' cast throws its rings. Each test runs in a batch of its own.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class MovesetGameTests {
    // Test coordinates: y=1 is the platform's floor block, entities stand at y=2

    private MovesetGameTests() {}

    private static boolean hurt(LivingEntity e) {
        return !e.isAlive() || e.getHealth() < e.getMaxHealth();
    }

    private static double addedDamage(ItemStack stack) {
        double added = 0;
        for (var entry : stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers()) {
            if (entry.attribute().value() == Attributes.ATTACK_DAMAGE.value()) {
                added += entry.modifier().amount();
            }
        }
        return added;
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "moveset_weapons")
    public static void theWeaponsAreSwords(GameTestHelper helper) {
        ItemStack longsword = new ItemStack(ModItems.SOLDIERS_LONGSWORD.get());
        ItemStack glitch = new ItemStack(ModItems.GLITCH_BLADE.get());
        ItemStack chakram = new ItemStack(ModItems.RING_CHAKRAM.get());
        helper.assertTrue(longsword.getItem() instanceof SwordItem, "the Soldier's Longsword is not a sword");
        helper.assertTrue(glitch.getItem() instanceof SwordItem, "the Glitch Blade is not a sword");
        helper.assertTrue(chakram.getItem() instanceof RingChakramItem, "the Ring Chakram is not one");
        // Iron tier (2) + 4; netherite tier (4) + 2; iron tier (2) + 1
        helper.assertTrue(Math.abs(addedDamage(longsword) - 6) < .01, "the longsword adds " + addedDamage(longsword) + " damage, not 6");
        helper.assertTrue(Math.abs(addedDamage(glitch) - 6) < .01, "the glitch blade adds " + addedDamage(glitch) + " damage, not 6");
        helper.assertTrue(Math.abs(addedDamage(chakram) - 3) < .01, "the chakram adds " + addedDamage(chakram) + " damage, not 3");
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "moveset_chakram_throw", timeoutTicks = 40)
    public static void aChakramThrowsARingOfLight(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new Vec3(4.5, 2, 1.5)));
        ItemStack chakram = new ItemStack(ModItems.RING_CHAKRAM.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, chakram);
        chakram.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        AABB around = new AABB(helper.absolutePos(new net.minecraft.core.BlockPos(4, 2, 1))).inflate(4);
        helper.assertTrue(!helper.getLevel().getEntitiesOfClass(RingScene.class, around).isEmpty(), "using a chakram threw no ring");
        helper.assertTrue(player.getCooldowns().isOnCooldown(chakram.getItem()), "the chakram did not cool down after a throw");
        helper.getLevel().getEntitiesOfClass(RingScene.class, around).forEach(RingScene::discard);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "moveset_blink", timeoutTicks = 40)
    public static void aBlinkCutsWhatItSkips(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        // A vindicator (it has an attack damage) facing south (+z), a husk on its way, another well off it
        Vindicator blinker = helper.spawnWithNoFreeWill(EntityType.VINDICATOR, new Vec3(4.5, 2, 2.5));
        blinker.setYRot(0);
        blinker.setYBodyRot(0);
        Husk onTheWay = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(4.5, 2, 4.5));
        Husk aside = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(8.5, 2, 4.5));
        int hit = EfActions.blink(blinker, 0, 2.5, 1.0f);
        helper.assertTrue(hurt(onTheWay), "the blink did not cut the husk on its way");
        helper.assertTrue(!hurt(aside), "the blink cut the husk well off its way");
        helper.assertTrue(hit == 1, "the blink hurt " + hit + " instead of 1");
        // Sideways: a blink to the right (west, for one facing south) reaches the husk there
        Husk right = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(1.5, 2, 2.5));
        EfActions.blink(blinker, 2.5, 0, 1.0f);
        helper.assertTrue(hurt(right), "a blink to the right did not reach the husk to the right");
        onTheWay.discard();
        aside.discard();
        right.discard();
        blinker.discard();
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "moveset_ring_cast", timeoutTicks = 40)
    public static void theRingCastThrowsItsRings(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Vindicator thrower = helper.spawnWithNoFreeWill(EntityType.VINDICATOR, new Vec3(4.5, 2, 2.5));
        AABB around = thrower.getBoundingBox().inflate(4);
        int before = helper.getLevel().getEntitiesOfClass(RingScene.class, around).size();
        EfActions.ringCast(thrower, 2);
        int after = helper.getLevel().getEntitiesOfClass(RingScene.class, around).size();
        helper.assertTrue(after - before == 2, "the cast threw " + (after - before) + " rings, not 2");
        helper.getLevel().getEntitiesOfClass(RingScene.class, around).forEach(RingScene::discard);
        thrower.discard();
        helper.succeed();
    }
}
