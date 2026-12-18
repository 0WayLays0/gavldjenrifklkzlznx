package com.waylays.arcanes.rp.incursion.elu;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The horned crown the chosen one of an incursion brings back from the End of Time (INSPIRED by the series Loki): worn
 * on the head, its two great golden horns drawn on whoever wears it (the item itself is not drawn there), a green light
 * drifting round them.
 */
public class HornedCrownItem extends Item implements Equipable {
    public HornedCrownItem(Properties properties) {
        super(properties);
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return this.swapWithEquipmentSlot(this, level, player, hand);
    }
}
