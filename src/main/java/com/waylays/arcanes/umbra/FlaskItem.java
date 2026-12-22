package com.waylays.arcanes.umbra;

import com.waylays.arcanes.registry.ModEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * One of the two potions in hand: drunk with a long right click, or set down sneaking (see {@link FlaskBlock}). The
 * Rootbound Flask is quickly drunk; the Phylactery's chain must be broken first, which takes longer.
 */
public class FlaskItem extends BlockItem {
    public static final int ROOTBOUND_TIME = 20 * 60, CHAINED_TIME = 20 * 90;

    public FlaskItem(Block block, Properties properties) {
        super(block, properties);
    }

    public boolean rootbound() {
        return getBlock() instanceof FlaskBlock b && b.kind() == FlaskBlock.Kind.ROOTBOUND;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player != null && !player.isSecondaryUseActive()) {
            // Not sneaking: it is drunk, even with a block in front of one
            return InteractionResult.PASS;
        }
        return super.useOn(context);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return rootbound() ? 32 : 50;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public SoundEvent getDrinkingSound() {
        return SoundEvents.HONEY_DRINK;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        super.onUseTick(level, entity, stack, remaining);
        if (!rootbound() && getUseDuration(stack, entity) - remaining == 14 && !level.isClientSide) {
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1, .8f);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide) {
            if (rootbound()) {
                entity.addEffect(new MobEffectInstance(ModEffects.ROOTBOUND, ROOTBOUND_TIME));
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.HANGING_ROOTS_PLACE, SoundSource.PLAYERS, 1.5f, .6f);
            } else {
                entity.addEffect(new MobEffectInstance(ModEffects.CHAINED_SOUL, CHAINED_TIME));
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.SOUL_ESCAPE, SoundSource.PLAYERS, 2, .7f);
            }
        }
        if (entity instanceof ServerPlayer player) {
            CriteriaTriggers.CONSUME_ITEM.trigger(player, stack);
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        stack.consume(1, entity);
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String key = "item.arcanes_oublies." + (rootbound() ? "rootbound_flask" : "chained_phylactery");
        tooltip.add(Component.translatable(key + ".what").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(key + ".time", (rootbound() ? ROOTBOUND_TIME : CHAINED_TIME) / 20).withStyle(ChatFormatting.BLUE));
        tooltip.add(Component.translatable("item.arcanes_oublies.flask.place").withStyle(ChatFormatting.DARK_GRAY));
    }
}
