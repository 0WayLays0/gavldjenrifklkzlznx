package com.waylays.arcanes.effect;

import com.waylays.arcanes.entity.umbra.HollowScene;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.umbra.UmbraScene;
import com.waylays.arcanes.registry.ModEffects;
import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

/**
 * Held by the void: turned to a shadow on the ground (Erasure) or shut in a ball of darkness (World in Hand). No step, no jump, no
 * blow, no spell; and, out of the world as they are, nothing but the void itself can hurt them either.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public class VoidHeldEffect extends MobEffect {
    public VoidHeldEffect() {
        super(MobEffectCategory.HARMFUL, 0x0A0B0F);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, ArcanesOublies.id("effect.void_held.movement_speed"), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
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
        return e.hasEffect(ModEffects.VOID_HELD);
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

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (event.getSource().getDirectEntity() instanceof UmbraScene || event.getSource().getDirectEntity() instanceof HollowScene || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        if (event.getSource().getDirectEntity() instanceof LivingEntity by && held(by) || held(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onCast(SpellPreCastEvent event) {
        if (held(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    /** No one steps out of the ball they are held in. */
    @SubscribeEvent
    public static void onDismount(EntityMountEvent event) {
        if (event.isDismounting() && !event.getLevel().isClientSide() && event.getEntityBeingMounted() instanceof UmbraScene scene
                && scene.keeps(event.getEntityMounting()) && event.getEntityMounting().isAlive() && !event.getEntityMounting().isRemoved()) {
            event.setCanceled(true);
        }
    }
}
