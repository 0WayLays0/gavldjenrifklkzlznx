package com.waylays.arcanes.merge;

import com.waylays.arcanes.ArcanesOublies;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.item.UniqueSpellBook;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** The merged addon's spellbooks that were made when they came with their spells and nothing else: whoever carries one finds it with room for more (see UniqueSpellBookMixin). */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class MergedBooks {
    private MergedBooks() {}

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer p && (p.tickCount + p.getId()) % 100 == 0) {
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                widen(p.getInventory().getItem(i));
            }
            widen(Utils.getPlayerSpellbookStack(p));
        }
    }

    private static void widen(ItemStack stack) {
        if (stack != null && stack.getItem() instanceof UniqueSpellBook book && ISpellContainer.isSpellContainer(stack)) {
            book.initializeSpellContainer(stack);
        }
    }
}
