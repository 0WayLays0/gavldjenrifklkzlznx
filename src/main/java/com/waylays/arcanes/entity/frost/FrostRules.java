package com.waylays.arcanes.entity.frost;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.KindScene;
import com.waylays.arcanes.entity.wall.Solid;
import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent;
import io.redspace.ironsspellbooks.damage.SpellDamageSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * What the cold changes in the game's own rules ({@link FrostScene}): a brittle body breaks under arms, a vault takes blows, a crystal feeds on whoever wears it, air
 * too cold takes at the first blow, no one is aimed at through the mist, and whoever moves on ice moves as one does on ice.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class FrostRules {
    private FrostRules() {}

    @SubscribeEvent
    public static void onHurt(LivingIncomingDamageEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide || event.getAmount() <= 0 || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        Entity by = event.getSource().getEntity();
        // Arms, not spells, break what the cold has made brittle
        if (by != null && !(event.getSource() instanceof SpellDamageSource) && FrostScene.cold(e) == 3) {
            event.setAmount(event.getAmount() * FrostScene.BRITTLE);
            FrostScene.warm(e);
            e.level().playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.GLASS_BREAK, e.getSoundSource(), 1.3f, 1.2f);
        }
        if (by != null) {
            event.setAmount(event.getAmount() * FrostScene.bared(e, by));
        }
        Vec3 from = event.getSource().getSourcePosition();
        event.setAmount(FrostScene.through(e, event.getAmount(), from));
    }

    @SubscribeEvent
    public static void onHurtDone(LivingDamageEvent.Post event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide || event.getNewDamage() <= 0) {
            return;
        }
        LivingEntity by = event.getSource().getEntity() instanceof LivingEntity l && l != e ? l : null;
        if (by != null) {
            FrostScene.spent(by);
            FrostScene.dared(by);
            FrostScene.reaped(e, by);
            FrostScene.blow(e, by);
        }
        FrostScene road = FrostScene.skating(e);
        if (road != null && event.getNewDamage() >= 4) {
            road.falls();
        }
        FrostScene sky = FrostScene.of(e, FrostScene.Kind.SILENCE);
        if (sky != null && by != null) {
            sky.broken(e);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCast(SpellPreCastEvent event) {
        if (!event.isCanceled() && !event.getEntity().level().isClientSide) {
            FrostScene.spent(event.getEntity());
            FrostScene.dared(event.getEntity());
        }
    }

    /** No one is aimed at through the mist. */
    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        LivingEntity to = event.getNewAboutToBeSetTarget(), e = event.getEntity();
        if (to != null && !e.level().isClientSide && FrostScene.blind(e, e.distanceTo(to))) {
            event.setCanceled(true);
        }
    }

    /** A blast tears it. */
    @SubscribeEvent
    public static void onBlast(ExplosionEvent.Detonate event) {
        if (!event.getLevel().isClientSide) {
            Vec3 at = event.getExplosion().center();
            KindScene.all(FrostScene.class, event.getLevel(), s -> s.getKind() == FrostScene.Kind.WHITEOUT && s.position().distanceTo(at) < s.size() + 2).forEach(FrostScene::torn);
        }
    }

    /** Whoever skates, whoever slips: on the side of the game that says where they are. */
    @SubscribeEvent
    public static void onTick(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LivingEntity e) || !Solid.All.moves(e)) {
            return;
        }
        FrostScene road = FrostScene.skating(e);
        if (road != null) {
            road.skate(e);
            return;
        }
        FrostScene rime = FrostScene.on(e, FrostScene.Kind.RIME);
        if (rime != null) {
            rime.slip(e);
        }
        FrostScene vault = e.isSprinting() ? FrostScene.of(e, FrostScene.Kind.VAULT) : null;
        if (vault != null && vault.state() == 0) {
            e.setSprinting(false);
        }
    }
}
