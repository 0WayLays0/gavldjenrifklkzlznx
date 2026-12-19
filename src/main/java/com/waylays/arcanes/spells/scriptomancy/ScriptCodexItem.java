package com.waylays.arcanes.spells.scriptomancy;

import io.redspace.ironsspellbooks.item.SpellBook;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * The Codex of Scriptomancy: a spellbook one can write in. Right-click opens its page, where a sentence of magic words is
 * written (see {@link Inscription}); sneaking, right-click equips it as any spellbook. Its tooltip reads the sentence.
 */
public class ScriptCodexItem extends SpellBook {
    public ScriptCodexItem(int slots, Properties properties) {
        super(slots, properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            return super.use(level, player, hand);
        }
        if (level.isClientSide) {
            com.waylays.arcanes.client.ScriptScreen.open(hand);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        Inscription ins = Inscription.of(stack);
        tooltip.add(ins.words().isEmpty() ? Component.translatable("gui.arcanes_oublies.scriptomancy.blank").withStyle(ChatFormatting.GRAY)
                : Component.translatable("gui.arcanes_oublies.scriptomancy.written", ins.text()).withStyle(ChatFormatting.GOLD));
        for (Inscription.Fusion f : ins.fusions()) {
            tooltip.add(Component.translatable("gui.arcanes_oublies.scriptomancy.fusion." + f.name().toLowerCase(java.util.Locale.ROOT))
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        tooltip.add(Component.translatable("gui.arcanes_oublies.scriptomancy.how").withStyle(ChatFormatting.DARK_GRAY));
    }
}
