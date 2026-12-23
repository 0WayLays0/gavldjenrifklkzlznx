package com.waylays.arcanes.item;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.exo.ExoScene;
import com.waylays.arcanes.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.List;

/** The Arachnid Exoskeleton, worn at the belt (a Curios slot; a right click puts it on): six mechanical legs at its bearer's hips, see {@link ExoScene}. */
public class ExoskeletonItem extends Item implements ICurioItem {
    public ExoskeletonItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean canEquipFromUse(SlotContext slotContext, ItemStack stack) {
        return true;
    }

    public static boolean wears(Player player) {
        return CuriosApi.getCuriosInventory(player).map(h -> h.isEquipped(ModItems.ARACHNID_EXOSKELETON.get())).orElse(false);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.arcanes_oublies.arachnid_exoskeleton.desc").withStyle(ChatFormatting.GRAY));
        for (String key : new String[]{"key.arcanes_oublies.exo_unfold", "key.pickItem", "key.arcanes_oublies.exo_strike"}) {
            tooltip.add(Component.translatable("item.arcanes_oublies.arachnid_exoskeleton." + key.substring(key.lastIndexOf('.') + 1).toLowerCase(java.util.Locale.ROOT), Component.keybind(key)).withStyle(ChatFormatting.DARK_RED));
        }
    }

    /** On whoever has just put it on. */
    @EventBusSubscriber(modid = ArcanesOublies.MODID)
    static final class Keeper {
        private Keeper() {}

        @SubscribeEvent
        static void onTick(PlayerTickEvent.Post event) {
            Player p = event.getEntity();
            if (!p.level().isClientSide && p.tickCount % 5 == 0 && p.isAlive() && !p.isSpectator() && ExoScene.worn(p) == null && wears(p)) {
                ExoScene.wear(p.level(), p);
            }
        }
    }
}
