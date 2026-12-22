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
import net.minecraft.world.effect.MobEffects;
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
 * One of the potions in hand: drunk with a long right click, or set down sneaking (see {@link FlaskBlock}). They are
 * quickly drunk, but for the Phylactery, whose chain must be broken first.
 */
public class FlaskItem extends BlockItem {
    public static final int ROOTBOUND_TIME = 20 * 60, CHAINED_TIME = 20 * 90, BLOODGLASS_TIME = 20 * 45, NIGHTCUT_TIME = 20 * 60;
    /** What the Bloodglass Bottle heals at once. */
    public static final float BLOODGLASS_HEAL = 10;

    public FlaskItem(Block block, Properties properties) {
        super(block, properties);
    }

    public FlaskBlock.Kind kind() {
        return getBlock() instanceof FlaskBlock b ? b.kind() : FlaskBlock.Kind.ROOTBOUND;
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
        return kind() == FlaskBlock.Kind.CHAINED ? 50 : 32;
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
        if (kind() == FlaskBlock.Kind.CHAINED && getUseDuration(stack, entity) - remaining == 14 && !level.isClientSide) {
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1, .8f);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide) {
            double x = entity.getX(), y = entity.getY(), z = entity.getZ();
            switch (kind()) {
                case ROOTBOUND -> {
                    entity.addEffect(new MobEffectInstance(ModEffects.ROOTBOUND, ROOTBOUND_TIME));
                    level.playSound(null, x, y, z, SoundEvents.HANGING_ROOTS_PLACE, SoundSource.PLAYERS, 1.5f, .6f);
                }
                case CHAINED -> {
                    entity.addEffect(new MobEffectInstance(ModEffects.CHAINED_SOUL, CHAINED_TIME));
                    level.playSound(null, x, y, z, SoundEvents.SOUL_ESCAPE, SoundSource.PLAYERS, 2, .7f);
                }
                case BLOODGLASS -> {
                    entity.heal(BLOODGLASS_HEAL);
                    entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, BLOODGLASS_TIME));
                    level.playSound(null, x, y, z, SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2, .8f);
                }
                case NIGHTCUT -> {
                    entity.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, NIGHTCUT_TIME));
                    entity.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, NIGHTCUT_TIME));
                    entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, NIGHTCUT_TIME));
                    level.playSound(null, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5f, .5f);
                }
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
        String key = "item.arcanes_oublies." + switch (kind()) {
            case ROOTBOUND -> "rootbound_flask";
            case CHAINED -> "chained_phylactery";
            case BLOODGLASS -> "bloodglass_bottle";
            case NIGHTCUT -> "nightcut_flacon";
        };
        int time = switch (kind()) {
            case ROOTBOUND -> ROOTBOUND_TIME;
            case CHAINED -> CHAINED_TIME;
            case BLOODGLASS -> BLOODGLASS_TIME;
            case NIGHTCUT -> NIGHTCUT_TIME;
        };
        tooltip.add(Component.translatable(key + ".what").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(key + ".time", time / 20).withStyle(ChatFormatting.BLUE));
        tooltip.add(Component.translatable("item.arcanes_oublies.flask.place").withStyle(ChatFormatting.DARK_GRAY));
    }
}
