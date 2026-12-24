package com.waylays.arcanes.entity.umbra;

import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModSpells;
import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

/**
 * What the world can do to one who is hollow: nothing, while they are nowhere; half, to a hole in the shape of someone; and,
 * to one behind a disc of black, a fifth of what comes from before them, the rest swallowed.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class HollowRules {
    private HollowRules() {}

    private static boolean nowhere(LivingEntity e) {
        return HollowScene.on(e, HollowScene.Kind.NOWHERE) != null;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingIncomingDamageEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide || event.isCanceled() || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        if (nowhere(e)) {
            event.setCanceled(true);
            return;
        }
        if (HollowScene.on(e, HollowScene.Kind.INCARNATE) != null) {
            event.setAmount(event.getAmount() * HollowScene.SPARED);
        }
        HollowScene disc = HollowScene.on(e, HollowScene.Kind.DISC);
        Vec3 from = event.getSource().getSourcePosition();
        if (disc != null && from != null && disc.between(e, from)) {
            disc.swallow(event.getAmount() * (1 - HollowScene.LET_THROUGH));
            event.setAmount(event.getAmount() * HollowScene.LET_THROUGH);
        }
    }

    /** Whom one strikes with their own hand, the Other strikes too. */
    @SubscribeEvent
    public static void onStruck(LivingDamageEvent.Post event) {
        if (event.getNewDamage() > 0 && event.getSource().getDirectEntity() instanceof LivingEntity by && !by.level().isClientSide && by != event.getEntity()) {
            HollowScene other = HollowScene.on(by, HollowScene.Kind.OTHER);
            if (other != null) {
                other.strikeWith(event.getEntity());
            }
        }
    }

    /** One who is nowhere strikes no one: the blow only brings them back. */
    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        Player player = event.getEntity();
        HollowScene s = HollowScene.on(player, HollowScene.Kind.NOWHERE);
        if (s != null) {
            event.setCanceled(true);
            if (!player.level().isClientSide) {
                s.takeBack(player);
            }
        }
    }

    /** Nor do they cast anything but their way back. */
    @SubscribeEvent
    public static void onCast(SpellPreCastEvent event) {
        if (!event.getSpellId().equals(ModSpells.NOWHERE.get().getSpellId()) && nowhere(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    /** No one can mean them harm: there is no one there. */
    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        LivingEntity to = event.getNewAboutToBeSetTarget();
        if (to instanceof Player && !to.level().isClientSide && nowhere(to)) {
            event.setCanceled(true);
        }
    }
}
