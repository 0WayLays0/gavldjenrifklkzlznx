package com.waylays.arcanes.entity.vigil;

import com.waylays.arcanes.ArcanesOublies;
import io.redspace.ironsspellbooks.entity.mobs.IMagicSummon;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * What the Order of the Vigil changes in the game's own rules ({@link VigilScene}): whoever dies leaves a Trace, bearers step before blows, a bell keeps the harm
 * done under it, no one strikes for nothing on hallowed ground, and while the gate stands its keeper's friends do not die.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class VigilRules {
    private VigilRules() {}

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof LivingEntity e && !e.level().isClientSide && e.isAlive() && !(e instanceof ArmorStand)) {
            Dead.walks(e);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingIncomingDamageEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide || event.isCanceled() || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        if (VigilScene.remembered(e) || VigilScene.on(e, VigilScene.Kind.SPECTRE) != null || event.getSource().is(DamageTypes.FALL) && VigilScene.of(e, VigilScene.Kind.STEP) != null) {
            event.setCanceled(true);
            return;
        }
        if (event.getSource().getEntity() instanceof LivingEntity by && by != e) {
            if (event.getAmount() > 0 && VigilScene.steppedBetween(e, by.position())) {
                event.setCanceled(true);
                return;
            }
            event.setAmount(event.getAmount() * VigilScene.learnt(by, e));
        }
    }

    @SubscribeEvent
    public static void onHurtDone(LivingDamageEvent.Post event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide || event.getNewDamage() <= 0) {
            return;
        }
        VigilScene.knocked(e);
        if (event.getSource().getEntity() instanceof LivingEntity by && by != e) {
            VigilScene.did(by, event.getNewDamage());
            VigilScene.struck(by);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDying(LivingDeathEvent event) {
        LivingEntity e = event.getEntity();
        if (!e.level().isClientSide && !event.isCanceled() && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && VigilScene.keptFromDeath(e)) {
            event.setCanceled(true);
        }
    }

    /** What is left of them, if there is anyone there to find it. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide || event.isCanceled() || e instanceof ArmorStand || e instanceof IMagicSummon || e.isSpectator()) {
            return;
        }
        if (e instanceof Player p) {
            VigilScene.fell(p);
        }
        if (e instanceof Player || e.level().hasNearbyAlivePlayer(e.getX(), e.getY(), e.getZ(), 48)) {
            VigilScene.trace(e, Dead.of(e, event.getSource()));
        }
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() != null && event.getEntity() instanceof Mob m && !m.level().isClientSide && VigilScene.afraid(m)) {
            event.setCanceled(true);
        }
    }

    /** One walks a dead one's steps to the last. */
    @SubscribeEvent
    public static void onDismount(EntityMountEvent event) {
        if (event.isDismounting() && !event.getLevel().isClientSide() && event.getEntityBeingMounted() instanceof VigilScene s && !s.isRemoved() && s.age(0) < VigilScene.STEP_TICKS
                && event.getEntityMounting().isAlive() && !event.getEntityMounting().isRemoved()) {
            event.setCanceled(true);
        }
    }
}
