package com.waylays.arcanes.item;

import com.waylays.arcanes.rp.screen.ScreenFilter;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * A white cane: used (right click), it taps the ground at one's feet. Those around hear it, and a blind player (/arcanes ecran
 * ... aveugle) sees its wave draw the outlines of what is around, farther than other sounds (rp/screen/client/BlindScreen).
 * Then it has to wait {@link #COOLDOWN} ticks, as the game shows on the item.
 */
public class CaneItem extends Item {
    /** One tap a second. */
    public static final int COOLDOWN = 20;

    public CaneItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server) {
            ScreenFilter.tap(server);
        }
        player.getCooldowns().addCooldown(this, COOLDOWN);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.arcanes_oublies.cane.desc").withStyle(ChatFormatting.GRAY));
    }
}
