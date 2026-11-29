package com.waylays.arcanes.item;

import com.waylays.arcanes.entity.rings.RingScene;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * A Ring Chakram: a ring blade of dark bronze, light enough to fight with one in each hand (with Epic Fight it has a
 * moveset of its own, see compat/epicfight). Used, it throws a ring of light that seeks the nearest foe and comes back
 * (the Rings school's throw), then has to cool for {@link #COOLDOWN} ticks.
 */
public class RingChakramItem extends SwordItem {
    public static final int COOLDOWN = 40;

    public RingChakramItem() {
        super(Tiers.IRON, new Properties().rarity(Rarity.RARE).attributes(SwordItem.createAttributes(Tiers.IRON, 1, -1.8f)));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            Vec3 look = player.getLookAngle();
            Vec3 at = player.getEyePosition().add(0, -.35, 0).add(look.scale(.8));
            float power = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) * .7f;
            RingScene.thrown(server, player, null, at, look, hand == InteractionHand.MAIN_HAND ? .3f : -.3f, 14, true, power);
            server.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CHAIN_HIT, SoundSource.PLAYERS, .9f, 1.4f);
            stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        }
        player.getCooldowns().addCooldown(this, COOLDOWN);
        player.swing(hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.arcanes_oublies.ring_chakram.desc").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
