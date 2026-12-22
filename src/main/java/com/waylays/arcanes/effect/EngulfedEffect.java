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
 * Engulfed (Alphard's Malleable Flesh): a mass of flesh wraps the victim and twists their limbs: no walking, no
 * jumping, no blow and no spell until it lets go. A player can tear free (the struggle on their screen, see
 * AlphardClient); a creature waits it out.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public class EngulfedEffect extends MobEffect {
    public EngulfedEffect() {
        super(MobEffectCategory.HARMFUL, 0x6A1E2A);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, ArcanesOublies.id("effect.engulfed.movement_speed"), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setDeltaMovement(0, Math.min(0, mob.getDeltaMovement().y), 0);
        }
        return true;
    }

    private static boolean held(LivingEntity e) {
        return e.hasEffect(ModEffects.ENGULFED);
    }

    /** Runs on both sides: a player's own client makes their jumps. */
    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (held(event.getEntity())) {
            event.getEntity().setDeltaMovement(event.getEntity().getDeltaMovement().multiply(1, 0, 1));
        }
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (held(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (event.getSource().getDirectEntity() instanceof LivingEntity by && held(by)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onCast(SpellPreCastEvent event) {
        if (held(event.getEntity())) {
            event.setCanceled(true);
        }
    }
}
