package com.waylays.arcanes.effect;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForgeMod;

/**
 * The void's body (Umbral Ascension): it flies, slowly and heavily, blows push it less and bite it less (a little less
 * still at each level). Kept up by the spell's scene, gone with it.
 */
public class UmbralFormEffect extends MobEffect {
    public UmbralFormEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x7890E0);
        addAttributeModifier(NeoForgeMod.CREATIVE_FLIGHT, ArcanesOublies.id("effect.umbral_form.flight"), 1, AttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(Attributes.ARMOR, ArcanesOublies.id("effect.umbral_form.armor"), 2.5, AttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(Attributes.ARMOR_TOUGHNESS, ArcanesOublies.id("effect.umbral_form.toughness"), 1, AttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, ArcanesOublies.id("effect.umbral_form.knockback"), .15, AttributeModifier.Operation.ADD_VALUE);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        entity.resetFallDistance();
        return true;
    }

    /** On the flyer's own client, each tick: it drifts, it does not dart (someone with their own flight keeps their speed). */
    public static void drift(Player player) {
        if (player.getAbilities().flying && !player.getAbilities().mayfly) {
            player.setDeltaMovement(player.getDeltaMovement().multiply(.9, .92, .9));
        }
    }
}
