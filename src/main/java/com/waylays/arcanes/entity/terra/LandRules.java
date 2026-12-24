package com.waylays.arcanes.entity.terra;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModSpells;
import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * What goes for those the land has hold of: one under it is out of reach, sees from its level, and does nothing there but
 * dig; one turned to stone strikes no one, and the first blow they are given breaks the stone, harder for it.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class LandRules {
    /** Those seen from the ground's level for now (each side has its own players). */
    private static final Set<Player> LOW = Collections.newSetFromMap(new WeakHashMap<>());

    private LandRules() {}

    private static boolean under(LivingEntity e) {
        return (e.level().isClientSide ? LandForms.of(e, LandScene.Kind.BURROW) : LandScene.on(e, LandScene.Kind.BURROW)) != null;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingIncomingDamageEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide || event.isCanceled() || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        if (under(e) || event.getSource().getDirectEntity() instanceof LivingEntity by && LandScene.on(by, LandScene.Kind.STATUE) != null) {
            event.setCanceled(true);
            return;
        }
        LandScene stone = LandScene.on(e, LandScene.Kind.STATUE);
        if (stone != null && stone.brittle()) {
            event.setAmount(event.getAmount() * LandScene.BREAKING);
            stone.breakUp();
        }
    }

    /** A blow from under the ground is no blow: it only brings them out. */
    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (!under(player)) {
            return;
        }
        event.setCanceled(true);
        LandScene s = player.level().isClientSide ? null : LandScene.on(player, LandScene.Kind.BURROW);
        if (s != null) {
            s.erupt(player);
        }
    }

    @SubscribeEvent
    public static void onCast(SpellPreCastEvent event) {
        if (!event.getSpellId().equals(ModSpells.BURROW.get().getSpellId()) && under(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof Player player && under(player)) {
            player.setDeltaMovement(player.getDeltaMovement().multiply(1, 0, 1));
        }
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        LivingEntity to = event.getNewAboutToBeSetTarget();
        if (to instanceof Player && !to.level().isClientSide && under(to)) {
            event.setCanceled(true);
        }
    }

    /** Under the ground, one is no higher than a mound (and goes where a mound can). */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        boolean low = under(player);
        if (low && player.getForcedPose() == null) {
            LOW.add(player);
            player.setForcedPose(Pose.SWIMMING);
        } else if (!low && LOW.remove(player) && player.getForcedPose() == Pose.SWIMMING) {
            player.setForcedPose(null);
        }
    }
}
