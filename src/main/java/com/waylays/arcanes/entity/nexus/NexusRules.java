package com.waylays.arcanes.entity.nexus;

import com.waylays.arcanes.ArcanesOublies;
import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent;
import net.minecraft.tags.DamageTypeTags;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

/** While the film of the Nexus lasts ({@link NexusScene}), those it holds can neither be hurt nor hurt: it is only to be seen. */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class NexusRules {
    private NexusRules() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (!event.getEntity().level().isClientSide && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && NexusScene.holds(event.getEntity()) != null) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() != null && !event.getEntity().level().isClientSide && NexusScene.holds(event.getNewAboutToBeSetTarget()) != null) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (NexusScene.holds(event.getEntity()) != null) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onCast(SpellPreCastEvent event) {
        if (!event.getEntity().level().isClientSide && NexusScene.holds(event.getEntity()) != null) {
            event.setCanceled(true);
        }
    }
}
