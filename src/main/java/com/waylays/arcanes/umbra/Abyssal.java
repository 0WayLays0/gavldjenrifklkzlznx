package com.waylays.arcanes.umbra;

import com.waylays.arcanes.entity.umbra.ForgeForm;
import com.waylays.arcanes.registry.ModItems;
import com.waylays.arcanes.spells.SpellUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/**
 * What the Abyssal Forge puts in a hand: solid, sharp, and only for a time. Each knows when it is to go back to the void:
 * it then comes apart wherever it is carried; let go of, it is gone at once. One got otherwise (a command) stays.
 */
public final class Abyssal {
    private static final String UNTIL = "arcanes_oublies:abyssal_until";
    public static final Tier TIER = Tiers.NETHERITE;

    private Abyssal() {}

    public static Item item(ForgeForm form) {
        return switch (form) {
            case AXE -> ModItems.ABYSSAL_AXE.get();
            case PICKAXE -> ModItems.ABYSSAL_PICKAXE.get();
            case SHIELD -> ModItems.ABYSSAL_SHIELD.get();
            default -> ModItems.ABYSSAL_BLADE.get();
        };
    }

    public static boolean is(ItemStack stack) {
        Item i = stack.getItem();
        return i instanceof Blade || i instanceof Axe || i instanceof Pickaxe || i instanceof Shield;
    }

    /** {@code form} out of the forge, there until {@code until} (the game's time), striking for {@code damage}. */
    public static ItemStack make(ForgeForm form, long until, float damage) {
        ItemStack stack = new ItemStack(item(form));
        CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.putLong(UNTIL, until));
        // A blow does what is asked, whatever the tier adds of its own (and the 1 of a bare hand)
        float more = Math.max(0, damage - 1 - TIER.getAttackDamageBonus());
        ItemAttributeModifiers sharp = switch (form) {
            case BLADE -> DiggerItem.createAttributes(TIER, more, -2.2f);
            case AXE -> DiggerItem.createAttributes(TIER, more * 1.6f, -3.1f);
            case PICKAXE -> DiggerItem.createAttributes(TIER, more * .3f, -2.8f);
            default -> null;
        };
        if (sharp != null) {
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS, sharp);
        }
        return stack;
    }

    /** Puts {@code stack} in {@code e}'s main hand, what they held going to a free place on them. False if they have none. */
    public static boolean give(LivingEntity e, ItemStack stack) {
        if (e instanceof Player player) {
            takeBack(player);
            Inventory bag = player.getInventory();
            ItemStack held = player.getMainHandItem();
            if (!held.isEmpty()) {
                int free = bag.getFreeSlot();
                if (free < 0) {
                    return false;
                }
                bag.setItem(free, held.copy());
            }
        }
        e.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return true;
    }

    /** What the forge gave them before goes back to the void: one thing at a time. */
    public static void takeBack(Player player) {
        Inventory bag = player.getInventory();
        for (int i = 0; i < bag.getContainerSize(); i++) {
            ItemStack s = bag.getItem(i);
            if (is(s) && until(s) > 0) {
                bag.setItem(i, ItemStack.EMPTY);
            }
        }
    }

    private static long until(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? 0 : data.copyTag().getLong(UNTIL);
    }

    private static void carried(ItemStack stack, Level level, Entity by) {
        long until = until(stack);
        if (level.isClientSide || until <= 0) {
            return;
        }
        long left = until - level.getGameTime();
        if (left <= 0) {
            stack.setCount(0);
            SpellUtil.particles(level, ParticleTypes.SQUID_INK, by.getX(), by.getY() + by.getBbHeight() * .5, by.getZ(), 10, .3, .3, .3, .03);
            level.playSound(null, by.getX(), by.getY(), by.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.2f, .6f);
        }
    }

    private static boolean letGo(ItemStack stack, ItemEntity entity) {
        if (entity.level().isClientSide || until(stack) <= 0) {
            return false;
        }
        SpellUtil.particles(entity.level(), ParticleTypes.SQUID_INK, entity.getX(), entity.getY() + .2, entity.getZ(), 8, .15, .15, .15, .02);
        entity.discard();
        return true;
    }

    /** A blow from it: a moment of darkness for whoever takes it. */
    private static void bite(LivingEntity target, @Nullable LivingEntity by) {
        if (!target.level().isClientSide) {
            SpellUtil.particles(target.level(), ParticleTypes.SQUID_INK, target.getX(), target.getY() + target.getBbHeight() * .6, target.getZ(), 4, .2, .2, .2, .04);
        }
    }

    public static class Blade extends SwordItem {
        public Blade(Properties properties) {
            super(TIER, properties);
        }

        @Override
        public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
            carried(stack, level, entity);
        }

        @Override
        public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
            return letGo(stack, entity);
        }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            bite(target, attacker);
            return super.hurtEnemy(stack, target, attacker);
        }
    }

    public static class Axe extends AxeItem {
        public Axe(Properties properties) {
            super(TIER, properties);
        }

        @Override
        public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
            carried(stack, level, entity);
        }

        @Override
        public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
            return letGo(stack, entity);
        }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            bite(target, attacker);
            return super.hurtEnemy(stack, target, attacker);
        }
    }

    public static class Pickaxe extends PickaxeItem {
        public Pickaxe(Properties properties) {
            super(TIER, properties);
        }

        @Override
        public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
            carried(stack, level, entity);
        }

        @Override
        public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
            return letGo(stack, entity);
        }
    }

    public static class Shield extends ShieldItem {
        public Shield(Properties properties) {
            super(properties);
        }

        @Override
        public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
            carried(stack, level, entity);
        }

        @Override
        public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
            return letGo(stack, entity);
        }

        /** Its name is its own (a shield's follows its banner's colour). */
        @Override
        public String getDescriptionId(ItemStack stack) {
            return getDescriptionId();
        }
    }
}
