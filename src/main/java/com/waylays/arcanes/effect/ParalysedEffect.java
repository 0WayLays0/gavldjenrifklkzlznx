package com.waylays.arcanes.effect;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModEffects;
import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

/**
 * Paralysed (the Philosopher's Stone's red lightning): no walking, no jumping, no blow and no spell until it passes.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public class ParalysedEffect extends MobEffect {
    public ParalysedEffect() {
        super(MobEffectCategory.HARMFUL, 0xD0203A);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, ArcanesOublies.id("effect.paralysed.movement_speed"), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.FLYING_SPEED, ArcanesOublies.id("effect.paralysed.flying_speed"), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    /** A creature stands still where it is (a player's own client already cannot walk). */
    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setDeltaMovement(0, Math.min(0, mob.getDeltaMovement().y), 0);
        }
        return true;
    }

    private static boolean paralysed(LivingEntity e) {
        return e.hasEffect(ModEffects.PARALYSED);
    }

    /** Runs on both sides: a player's own client makes their jumps. */
    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (paralysed(event.getEntity())) {
            event.getEntity().setDeltaMovement(event.getEntity().getDeltaMovement().multiply(1, 0, 1));
        }
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (paralysed(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    /** A creature's own blow (not its arrows already flying) is stopped. */
    @SubscribeEvent
    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (event.getSource().getDirectEntity() instanceof LivingEntity by && paralysed(by)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onCast(SpellPreCastEvent event) {
        if (paralysed(event.getEntity())) {
            event.setCanceled(true);
        }
    }
}
