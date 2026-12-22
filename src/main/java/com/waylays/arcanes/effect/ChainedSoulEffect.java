package com.waylays.arcanes.effect;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.spells.SpellUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Chained Soul (the Chained Phylactery): the lightning of the soul shut in the flask runs in whoever drank it. Each blow
 * they strike with their own hand leaps on to {@link #LEAPS} foes near the one struck; and once, when they should die,
 * the chain holds: they stay, with {@link #LEFT} of their health, the lightning thrown out all round them, and it is over.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public class ChainedSoulEffect extends MobEffect {
    public static final int LEAPS = 3;
    public static final float LEAP_RANGE = 5, SHARE = .5f, LEFT = .4f, LAST_BURST = 8;
    /** The lightning's own blows never set off more of it. */
    private static boolean leaping;

    public ChainedSoulEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x7A5CFF);
    }

    private static void bolt(LivingEntity from, Vec3 a, Vec3 b) {
        int n = Math.max(3, (int) (a.distanceTo(b) * 4));
        for (int i = 0; i <= n; i++) {
            Vec3 at = a.lerp(b, i / (double) n);
            SpellUtil.particles(from.level(), ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 1, .08, .08, .08, .02);
        }
        SpellUtil.particles(from.level(), ParticleTypes.WITCH, b.x, b.y, b.z, 5, .2, .3, .2, .05);
    }

    private static List<LivingEntity> near(LivingEntity who, LivingEntity except, Vec3 at, double range, int most) {
        List<LivingEntity> foes = SpellUtil.enemiesAround(who.level(), at, range, who, e -> e != except && !e.isSpectator());
        foes.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(at)));
        return new ArrayList<>(foes.subList(0, Math.min(most, foes.size())));
    }

    @SubscribeEvent
    public static void onBlow(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        LivingEntity struck = event.getEntity();
        if (leaping || struck.level().isClientSide || event.getNewDamage() <= 0 || !(source.getDirectEntity() instanceof LivingEntity by)
                || by != source.getEntity() || by == struck || !by.hasEffect(ModEffects.CHAINED_SOUL)) {
            return;
        }
        leaping = true;
        try {
            Vec3 from = struck.position().add(0, struck.getBbHeight() * .6, 0);
            for (LivingEntity e : near(by, struck, from, LEAP_RANGE, LEAPS)) {
                bolt(by, from, e.position().add(0, e.getBbHeight() * .6, 0));
                e.hurt(by.damageSources().indirectMagic(by, by), event.getNewDamage() * SHARE);
            }
            by.level().playSound(null, struck.getX(), struck.getY(), struck.getZ(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, .25f, 2);
        } finally {
            leaping = false;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide || !e.hasEffect(ModEffects.CHAINED_SOUL) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        event.setCanceled(true);
        e.setHealth(Math.max(1, e.getMaxHealth() * LEFT));
        e.removeEffect(ModEffects.CHAINED_SOUL);
        e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 2));
        Vec3 from = e.position().add(0, e.getBbHeight() * .5, 0);
        leaping = true;
        try {
            for (LivingEntity foe : near(e, e, from, 7, 8)) {
                bolt(e, from, foe.position().add(0, foe.getBbHeight() * .5, 0));
                foe.hurt(e.damageSources().indirectMagic(e, e), LAST_BURST);
            }
        } finally {
            leaping = false;
        }
        SpellUtil.particles(e.level(), ParticleTypes.WITCH, from.x, from.y, from.z, 40, .5, .8, .5, .3);
        e.level().playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 2, .7f);
        e.level().playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, .8f, .7f);
    }
}
