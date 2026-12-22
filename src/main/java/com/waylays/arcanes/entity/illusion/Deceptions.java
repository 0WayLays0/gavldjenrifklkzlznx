package com.waylays.arcanes.entity.illusion;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.illusion.IllusionScene.Kind;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

/**
 * What those under an illusion do, believing it: creatures do not go after one they do not see or take for one of their
 * own; those who misjudge distances strike beside; and an illusion ends when its caster gives themself away.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class Deceptions {
    /** How often a creature that misjudges where things are strikes beside. */
    public static final float MISSES = .65f;

    private Deceptions() {}

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (target == null || !(event.getEntity() instanceof Mob mob) || mob.level().isClientSide || IllusionForms.none(false)) {
            return;
        }
        IllusionScene mask = IllusionForms.of(target, Kind.MASK);
        if (IllusionForms.unseen(mob, target) || mask != null && mask.deceives(mob)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBlow(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        Entity by = event.getSource().getEntity(), with = event.getSource().getDirectEntity();
        if (victim.level().isClientSide || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        // A player aims at what they see: they need no luck to miss (see IllusionClient)
        if (by instanceof Mob mob && by != victim && mob.hasEffect(ModEffects.DISTORTED) && (with == by || with instanceof Projectile) && mob.getRandom().nextFloat() < MISSES) {
            event.setCanceled(true);
            victim.level().playSound(null, victim.getX(), victim.getY() + 1, victim.getZ(), ModSounds.ILLUSION_MISS.get(), SoundSource.PLAYERS, .8f, 1.1f);
            return;
        }
        if (IllusionForms.none(false)) {
            return;
        }
        if (by instanceof LivingEntity && by != victim) {
            IllusionScene veil = IllusionForms.of(by, Kind.VEIL), mask = IllusionForms.of(by, Kind.MASK), blind = IllusionForms.of(victim, Kind.BLIND);
            if (veil != null) {
                veil.end();
            }
            if (mask != null) {
                mask.strikes(victim);
            }
            if (blind != null && blind.casterId() == by.getId()) {
                blind.end();
            }
        }
        IllusionScene worn = IllusionForms.of(victim, Kind.MASK);
        if (worn != null) {
            worn.slip();
        }
    }

    /** One does not strike whom one does not notice. */
    @SubscribeEvent
    public static void onStrike(AttackEntityEvent event) {
        Player player = event.getEntity();
        IllusionScene blind = IllusionForms.of(player, Kind.BLIND);
        if (blind != null && blind.casterId() == event.getTarget().getId()) {
            event.setCanceled(true);
        }
    }

    /** What a creature shoots goes where it thinks its target is. */
    @SubscribeEvent
    public static void onShot(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && !event.loadedFromDisk() && event.getEntity() instanceof Projectile shot
                && shot.getOwner() instanceof Mob mob && mob.hasEffect(ModEffects.DISTORTED)) {
            float a = (.16f + .2f * mob.getRandom().nextFloat()) * (mob.getRandom().nextBoolean() ? 1 : -1);
            Vec3 v = shot.getDeltaMovement();
            shot.setDeltaMovement(v.yRot(a));
        }
    }

    /** One who has vanished is not heard walking either. */
    @SubscribeEvent
    public static void onSound(PlayLevelSoundEvent.AtPosition event) {
        if (event.getLevel().isClientSide() || event.getSource() != SoundSource.PLAYERS || event.getSound() == null || IllusionForms.none(false)
                || !event.getSound().value().getLocation().getPath().endsWith(".step")) {
            return;
        }
        for (Player p : event.getLevel().players()) {
            if (p.position().distanceToSqr(event.getPosition()) < .3 && IllusionForms.of(p, Kind.VEIL) != null) {
                event.setCanceled(true);
                return;
            }
        }
    }
}
