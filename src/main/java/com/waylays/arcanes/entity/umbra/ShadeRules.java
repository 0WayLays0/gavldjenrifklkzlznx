package com.waylays.arcanes.entity.umbra;

import java.util.WeakHashMap;
import java.util.Set;
import java.util.Collections;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.minecraft.world.phys.AABB;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.HeldPose;
import com.waylays.arcanes.registry.ModSpells;
import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * What it is to be a shadow, or in the hands of one ({@link ShadeScene}): one who is a spill on the ground cannot be struck,
 * and goes up walls; what is done to one who is within another is done to the other; one held does nothing; and one whose
 * shadow watches over them does not die.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class ShadeRules {
    private static final HeldPose LOW = new HeldPose(Pose.SWIMMING);
    private static final float SEES = 1.25f, CRAWLS = .45f;
    /** Those who have the measures of the body they are in, kept apart for each side of the game (see HeldPose). */
    private static final Set<Player> SERVER = Collections.newSetFromMap(new WeakHashMap<>()), CLIENT = Collections.newSetFromMap(new WeakHashMap<>());

    private ShadeRules() {}

    /** The scene of {@code kind} {@code e} has at work, on either side. */
    private static ShadeScene of(LivingEntity e, ShadeScene.Kind kind) {
        return e.level().isClientSide ? ShadeForms.of(e, kind) : ShadeScene.of(e, kind);
    }

    /** Spilt on the ground, and not yet on their way up. */
    private static ShadeScene spilt(LivingEntity e) {
        ShadeScene s = ShadeScene.shadow(e) ? of(e, ShadeScene.Kind.POOL) : null;
        return s != null && s.state() == 0 ? s : null;
    }

    /** On their way, along the ground, into someone. */
    private static boolean goingIn(LivingEntity e) {
        ShadeScene s = ShadeScene.shadow(e) ? of(e, ShadeScene.Kind.POSSESS) : null;
        return s != null && s.state() == 0;
    }

    /** The body they are in, if any. */
    @Nullable
    private static LivingEntity body(LivingEntity e) {
        ShadeScene s = ShadeScene.shadow(e) ? of(e, ShadeScene.Kind.POSSESS) : null;
        return s != null && s.state() == 1 ? s.victim() : null;
    }

    /** Whether {@code a} and {@code b} do not feel each other: one of them is a shadow (spells/mixin/EntityPushMixin). A body would push the one within it on at every step. */
    public static boolean through(Entity a, Entity b) {
        return a instanceof Player p && ShadeScene.shadow(p) || b instanceof Player q && ShadeScene.shadow(q);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingIncomingDamageEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide || event.isCanceled() || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        if (event.getSource().is(DamageTypes.IN_WALL) && ShadeScene.holding(e) != null || ShadeScene.of(e, ShadeScene.Kind.POOL) != null) {
            event.setCanceled(true);
            return;
        }
        ShadeScene harrow = ShadeScene.of(e, ShadeScene.Kind.HARROW);
        if (harrow != null && (harrow.guarded() || event.getSource().is(DamageTypeTags.IS_FALL) || event.getSource().is(DamageTypes.IN_WALL))) {
            event.setCanceled(true);
            return;
        }
        ShadeScene within = ShadeScene.of(e, ShadeScene.Kind.POSSESS);
        if (within != null) {
            // There is no one there but the body they are in
            event.setCanceled(true);
            LivingEntity body = within.victim();
            if (within.state() == 1 && body != null && body != event.getSource().getEntity() && !event.getSource().is(DamageTypes.IN_WALL)) {
                body.hurt(event.getSource(), event.getAmount());
            }
        }
    }

    /** One whose shadow watches over them does not die of anything but the end of the world. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide || event.isCanceled() || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        ShadeScene watch = ShadeScene.of(e, ShadeScene.Kind.WAKE);
        if (watch != null) {
            event.setCanceled(true);
            watch.refuse(e);
        }
    }

    /** One held strikes no one; one spilt on the ground only gets up; one within another strikes with their hand (see ShadePackets). */
    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        Player player = event.getEntity();
        ShadeScene pool = spilt(player);
        if (pool != null || ShadeScene.holding(player) != null || of(player, ShadeScene.Kind.POSSESS) != null) {
            event.setCanceled(true);
            if (pool != null && !player.level().isClientSide) {
                pool.rise(player);
            }
        }
    }

    @SubscribeEvent
    public static void onCast(SpellPreCastEvent event) {
        Player e = event.getEntity();
        String id = event.getSpellId();
        if (ShadeScene.holding(e) != null || spilt(e) != null && !id.equals(ModSpells.SHADOW_POOL.get().getSpellId())
                || of(e, ShadeScene.Kind.POSSESS) != null && !id.equals(ModSpells.POSSESSION.get().getSpellId())) {
            event.setCanceled(true);
        }
    }

    /** No one can mean them harm: there is no one to be seen. */
    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        LivingEntity to = event.getNewAboutToBeSetTarget();
        if (to instanceof Player && !to.level().isClientSide && (ShadeScene.of(to, ShadeScene.Kind.POOL) != null || ShadeScene.of(to, ShadeScene.Kind.POSSESS) != null)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof Player player && spilt(player) != null) {
            player.setDeltaMovement(player.getDeltaMovement().multiply(1, 0, 1));
        }
    }

    /** No one steps out of a hand that holds them. */
    @SubscribeEvent
    public static void onDismount(EntityMountEvent event) {
        if (event.isDismounting() && !event.getLevel().isClientSide() && event.getEntityBeingMounted() instanceof ShadeScene scene
                && scene.keeps(event.getEntityMounting()) && event.getEntityMounting().isAlive() && !event.getEntityMounting().isRemoved()) {
            event.setCanceled(true);
        }
    }

    /** How high one spilt on the ground sees from: as high as they knelt, if there is room, that they see where they run. */
    private static float sees(Player player) {
        Vec3 at = player.position();
        return player.level().noCollision(player, new AABB(at.x - .25, at.y + .7, at.z - .25, at.x + .25, at.y + SEES + .2, at.z + .25)) ? SEES : .4f;
    }

    @SubscribeEvent
    public static void onSize(EntityEvent.Size event) {
        if (!(event.getEntity() instanceof Player player) || player.tickCount <= 0) {
            return;
        }
        LivingEntity body = body(player);
        if (body != null) {
            // As tall, as wide as they are, and seeing from their eyes
            event.setNewSize(body.getDimensions(body.getPose()));
        } else if (event.getPose() == Pose.SWIMMING && spilt(player) != null) {
            event.setNewSize(event.getNewSize().withEyeHeight(sees(player)));
        } else if (event.getPose() == Pose.SWIMMING && goingIn(player)) {
            event.setNewSize(event.getNewSize().withEyeHeight(CRAWLS));
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        boolean flat = spilt(player) != null;
        LOW.hold(player, flat || goingIn(player));
        LivingEntity body = body(player);
        Set<Player> worn = player.level().isClientSide ? CLIENT : SERVER;
        if (body != null ? worn.add(player) || Math.abs(player.getEyeHeight() - body.getEyeHeight()) > .01f : worn.remove(player)) {
            player.refreshDimensions();
        }
        if (flat && player.getPose() == Pose.SWIMMING && Math.abs(player.getEyeHeight() - sees(player)) > .05f) {
            player.refreshDimensions();
        }
        if (flat && player.level().isClientSide && player.horizontalCollision && (player.zza != 0 || player.xxa != 0)) {
            // Up whatever is in the way, as a shadow goes
            Vec3 go = player.getDeltaMovement();
            player.setDeltaMovement(go.x, .24, go.z);
        }
    }
}
