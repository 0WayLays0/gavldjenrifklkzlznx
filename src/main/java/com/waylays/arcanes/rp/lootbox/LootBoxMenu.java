package com.waylays.arcanes.rp.lootbox;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** What is in a loot box, seen as a chest: things are taken from it, never put in it. */
final class LootBoxMenu extends AbstractContainerMenu {
    private final LootBoxBlockEntity box;

    LootBoxMenu(int id, Inventory inventory, LootBoxBlockEntity box) {
        super(MenuType.GENERIC_9x3, id);
        this.box = box;
        for (int i = 0; i < LootBoxBlockEntity.SLOTS; i++) {
            addSlot(new Slot(box.contents, i, 8 + i % 9 * 18, 18 + i / 9 * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        for (int i = 0; i < 27; i++) {
            addSlot(new Slot(inventory, 9 + i, 8 + i % 9 * 18, 85 + i / 9 * 18));
        }
        for (int i = 0; i < 9; i++) {
            addSlot(new Slot(inventory, i, 8 + i * 18, 143));
        }
        box.seen(1);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (index >= LootBoxBlockEntity.SLOTS || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem(), before = stack.copy();
        if (!moveItemStackTo(stack, LootBoxBlockEntity.SLOTS, slots.size(), true)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return !box.isRemoved() && player.canInteractWithBlock(box.getBlockPos(), 4);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) {
            box.seen(-1);
        }
    }
}
