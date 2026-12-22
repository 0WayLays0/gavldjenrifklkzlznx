package com.waylays.arcanes.entity.magnet;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModEffects;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;

/**
 * What a magnet acts on: things of iron, gold, copper and netherite. Items and creatures can be added with the tags
 * {@code arcanes_oublies:metallic}; tools and armour of the game's metals count by themselves. One who wears or holds some is
 * drawn the harder the more of it they have; one struck by magnetised iron (see {@link ModEffects#MAGNETIZED}) counts as if
 * they wore some.
 */
public final class Metallic {
    public static final TagKey<Item> ITEMS = TagKey.create(Registries.ITEM, ArcanesOublies.id("metallic"));
    public static final TagKey<EntityType<?>> ENTITIES = TagKey.create(Registries.ENTITY_TYPE, ArcanesOublies.id("metallic"));

    private Metallic() {}

    private static boolean metal(Tier tier) {
        return tier == Tiers.IRON || tier == Tiers.GOLD || tier == Tiers.NETHERITE;
    }

    public static boolean is(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.is(ITEMS)) {
            return true;
        }
        if (stack.getItem() instanceof TieredItem tool) {
            return metal(tool.getTier());
        }
        if (stack.getItem() instanceof ArmorItem armor) {
            var made = armor.getMaterial();
            return made.equals(ArmorMaterials.IRON) || made.equals(ArmorMaterials.GOLD) || made.equals(ArmorMaterials.CHAIN) || made.equals(ArmorMaterials.NETHERITE);
        }
        return false;
    }

    /** Which things that are not alive a magnet moves: dropped metal, minecarts, arrows and tridents, falling anvils. */
    public static boolean thing(Entity e) {
        if (e instanceof LivingEntity) {
            return false;
        }
        return e instanceof ItemEntity item ? is(item.getItem())
                : e instanceof AbstractMinecart || e instanceof AbstractArrow || e.getType().is(ENTITIES)
                || e instanceof FallingBlockEntity falling && is(new ItemStack(falling.getBlockState().getBlock()));
    }

    /** How much of a creature is metal, from 0 (none: no magnet moves it) to 1. */
    public static float share(LivingEntity e) {
        if (e.getType().is(ENTITIES)) {
            return 1;
        }
        float k = e.hasEffect(ModEffects.MAGNETIZED) ? .6f : 0;
        for (ItemStack worn : e.getArmorSlots()) {
            k += is(worn) ? .2f : 0;
        }
        k += is(e.getMainHandItem()) ? .2f : 0;
        k += is(e.getOffhandItem()) ? .2f : 0;
        k += is(e.getItemBySlot(EquipmentSlot.BODY)) ? .5f : 0;
        return Math.min(1, k);
    }
}
