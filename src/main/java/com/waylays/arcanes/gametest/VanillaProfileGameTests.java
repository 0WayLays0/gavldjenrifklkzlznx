package com.waylays.arcanes.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.creature.CreatureNet;
import com.waylays.arcanes.entity.creature.CreatureProfiles;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Server-side checks run by CI for /arcanes creature on the game's own creatures: they are listed; a profile gives a
 * mooshroom its health and its name, and its loot is replaced by an item taken whole (its custom name kept), as many as
 * set; a vindicator that never fights does not set upon anyone. The profiles are cleared again after.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class VanillaProfileGameTests {
    private VanillaProfileGameTests() {}

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "creature_vanilla", timeoutTicks = 60)
    public static void anyCreatureTakesItsProfile(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        ResourceLocation cow = ResourceLocation.withDefaultNamespace("mooshroom");
        helper.assertTrue(CreatureNet.editable(cow) && CreatureNet.editable(ResourceLocation.withDefaultNamespace("zombie")),
                "the game's creatures are not in the editor");
        helper.assertTrue(!CreatureNet.editable(ResourceLocation.withDefaultNamespace("player")), "players are in the editor");
        ItemStack treasure = new ItemStack(Items.DIAMOND);
        treasure.set(DataComponents.CUSTOM_NAME, Component.literal("Trésor"));
        JsonObject json = new JsonObject();
        JsonObject stats = new JsonObject();
        stats.addProperty("health", 30);
        json.add("stats", stats);
        json.addProperty("name", "Porcinet");
        json.addProperty("replace_loot", true);
        JsonObject drop = new JsonObject();
        drop.addProperty("id", "minecraft:diamond");
        drop.addProperty("min", 2);
        drop.addProperty("max", 2);
        drop.addProperty("chance", 1.0);
        drop.addProperty("item", treasure.save(helper.getLevel().registryAccess()).toString());
        JsonArray drops = new JsonArray();
        drops.add(drop);
        json.add("drops", drops);
        CreatureProfiles.set(cow, json);
        MushroomCow m;
        try {
            m = helper.spawnWithNoFreeWill(EntityType.MOOSHROOM, new Vec3(4.5, 2, 4.5));
            helper.assertTrue(Math.abs(m.getMaxHealth() - 30) < .01, "the profile did not set its health: " + m.getMaxHealth());
            helper.assertTrue(m.getCustomName() != null && m.getCustomName().getString().equals("Porcinet"), "the profile did not name it");
            m.kill();
        } catch (RuntimeException e) {
            CreatureProfiles.set(cow, new JsonObject());
            throw e;
        }
        helper.runAfterDelay(2, () -> {
            CreatureProfiles.set(cow, new JsonObject());
            List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class, m.getBoundingBox().inflate(3));
            int diamonds = 0;
            for (ItemEntity it : items) {
                helper.assertTrue(it.getItem().is(Items.DIAMOND) || it.getItem().is(Items.RED_MUSHROOM),
                        "its own loot was not replaced: " + it.getItem());
                if (it.getItem().is(Items.DIAMOND)) {
                    helper.assertTrue(it.getItem().getHoverName().getString().equals("Trésor"), "the item was not dropped whole");
                    diamonds += it.getItem().getCount();
                }
            }
            helper.assertTrue(diamonds == 2, "it dropped " + diamonds + " of the item, not 2");
            GameTestSetup.clearLeftovers(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "creature_vanilla_passive", timeoutTicks = 40)
    public static void aPeacefulCreatureSetsUponNoOne(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        ResourceLocation id = ResourceLocation.withDefaultNamespace("vindicator");
        JsonObject json = new JsonObject();
        json.addProperty("hostility", "passive");
        CreatureProfiles.set(id, json);
        try {
            Vindicator v = helper.spawnWithNoFreeWill(EntityType.VINDICATOR, new Vec3(2.5, 2, 2.5));
            net.minecraft.server.level.ServerPlayer p = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(),
                    new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "peace_tester"));
            v.setTarget(p);
            helper.assertTrue(v.getTarget() == null, "the peaceful vindicator set upon a player");
        } finally {
            CreatureProfiles.set(id, new JsonObject());
        }
        GameTestSetup.clearLeftovers(helper);
        helper.succeed();
    }
}
