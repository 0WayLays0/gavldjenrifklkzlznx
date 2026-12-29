package com.waylays.arcanes.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A plain thing whose tooltip says what it is for: the healers' needle, bandage, scalpel, crutch and syringe, and the
 * whetstone ({@code metier/Grindstone}). The scalpel heals internal damage, and leaves a cut to sew. The needle and the bandage are worked
 * with in their minigame ({@code rp/medical/Care}); the others do nothing by themselves (the game masters choose what
 * they heal, {@code /arcanes setitemconséquence}). Its tooltip says what it is for.
 */
public class MedicalItem extends Item {
    private final String description;

    public MedicalItem(String name, Properties properties) {
        super(properties);
        this.description = "item.arcanes_oublies." + name + ".desc";
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(description).withStyle(ChatFormatting.GRAY));
    }
}
