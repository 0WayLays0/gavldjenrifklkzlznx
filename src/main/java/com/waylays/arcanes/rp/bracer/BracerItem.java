package com.waylays.arcanes.rp.bracer;

import com.waylays.arcanes.rp.RpConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.List;

/** The staff's bracer, worn on the forearm (a Curios slot; a right click puts it on): it only goes on, and only opens, for the staff. See {@link Bracer}. */
public class BracerItem extends Item implements ICurioItem {
    public BracerItem(Properties properties) {
        super(properties);
    }

    /** Whether {@code p} is of the staff. */
    public static boolean staff(Player p) {
        return p.hasPermissions(RpConfig.get(RpConfig.HORROR_PERMISSION, 2));
    }

    @Override
    public boolean canEquip(SlotContext slotContext, ItemStack stack) {
        return slotContext.entity() instanceof Player p && staff(p);
    }

    @Override
    public boolean canEquipFromUse(SlotContext slotContext, ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.arcanes_oublies.overseer_bracer.desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.arcanes_oublies.overseer_bracer.use").withStyle(ChatFormatting.AQUA));
    }
}
