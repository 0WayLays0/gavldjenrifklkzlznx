package com.waylays.arcanes.umbra;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.umbra.HollowScene;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.SpellUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * The longsword of the void: long, heavy, never worn out. It reaches further than any sword; a right click, for one the void
 * answers to, draws a cut through the world before them; and with it in hand, the shadows of Passing Shadow strike harder.
 */
public class AbyssalLongsword extends SwordItem {
    /** What its cut is worth, how far it goes, how long before another. */
    private static final float CUT = 24, FAR = 16;
    private static final int AGAIN = 50;

    public AbyssalLongsword() {
        super(Tiers.NETHERITE, new Item.Properties().rarity(Rarity.EPIC).fireResistant().component(DataComponents.UNBREAKABLE, new Unbreakable(false))
                .attributes(SwordItem.createAttributes(Tiers.NETHERITE, 19, -2.5f)
                        .withModifierAdded(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(ArcanesOublies.id("abyssal_reach"), 1.5, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)));
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!target.level().isClientSide) {
            SpellUtil.particles(target.level(), ParticleTypes.SQUID_INK, target.getX(), target.getY() + target.getBbHeight() * .6, target.getZ(), 5, .2, .2, .2, .04);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || !VoidBearers.may(player)) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            HollowScene.cut(level, player, ModSpells.SEVERANCE.get(), 1, level.random.nextInt(2), FAR, CUT).alone();
        }
        player.swing(hand, true);
        player.getCooldowns().addCooldown(this, AGAIN);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.arcanes_oublies.abyssal_blade.cut").withStyle(ChatFormatting.DARK_GRAY));
    }
}
