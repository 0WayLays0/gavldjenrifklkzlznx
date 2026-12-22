package com.waylays.arcanes.effect;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModEffects;
import io.redspace.ironsspellbooks.damage.SpellDamageSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Plates of granite worn (Granite Bastion), one layer for each degree: armour, a body blows hardly move, and less still of
 * what a hand, a blade or an arrow does; and each layer weighs on the legs. Kept up by the spell's scene.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public class GraniteBastionEffect extends MobEffect {
    /** The share of a blow of the body each layer stops, over what armour does. */
    public static final float STOPPED = .15f;

    public GraniteBastionEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x8C8E92);
        addAttributeModifier(Attributes.ARMOR, ArcanesOublies.id("effect.granite_bastion.armor"), 6, AttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(Attributes.ARMOR_TOUGHNESS, ArcanesOublies.id("effect.granite_bastion.toughness"), 2, AttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, ArcanesOublies.id("effect.granite_bastion.knockback"), .25, AttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, ArcanesOublies.id("effect.granite_bastion.speed"), -.09, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.JUMP_STRENGTH, ArcanesOublies.id("effect.granite_bastion.jump"), -.05, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    /** Whether {@code source} is a blow of the body (a hand, a blade, an arrow), not of magic. */
    public static boolean isBodily(DamageSource source) {
        return !(source instanceof SpellDamageSource) && !source.is(DamageTypeTags.BYPASSES_ARMOR)
                && (source.is(DamageTypeTags.IS_PROJECTILE) || source.getDirectEntity() instanceof LivingEntity);
    }

    @SubscribeEvent
    public static void onIncoming(LivingIncomingDamageEvent event) {
        MobEffectInstance worn = event.getEntity().getEffect(ModEffects.GRANITE_BASTION);
        if (worn != null && isBodily(event.getSource())) {
            event.setAmount(event.getAmount() * (1 - STOPPED * Math.min(3, worn.getAmplifier() + 1)));
        }
    }
}
