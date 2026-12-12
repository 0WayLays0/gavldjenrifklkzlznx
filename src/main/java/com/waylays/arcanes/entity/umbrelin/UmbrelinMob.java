package com.waylays.arcanes.entity.umbrelin;

import com.waylays.arcanes.entity.creature.CreatureMob;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.spells.SpellUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * An Umbrelin: a creature of violet shadow, heavy and slow but hard to touch: a blow aimed at it often finds only the
 * smear of shadow it leaves as it slips a step or two aside. Its armour shrugs off blows during its wind-ups (it is not
 * broken off by them). Umbrelins fight together: their blows pass through one another.
 */
public abstract class UmbrelinMob extends CreatureMob {
    /** The violet of their shadow and flames. */
    public static final DustParticleOptions SHADOW = new DustParticleOptions(new Vector3f(.62f, .32f, 1f), 1.4f);
    public static final DustParticleOptions SHADOW_DARK = new DustParticleOptions(new Vector3f(.2f, .12f, .3f), 1.8f);

    protected UmbrelinMob(EntityType<? extends UmbrelinMob> type, Level level) {
        super(type, level);
        xpReward = 20;
    }

    @Override
    protected boolean staggers() {
        return false;
    }

    @Override
    protected int deathTicks() {
        return 36;
    }

    /** Slips a step or two aside (whichever side is free), out of the blow's way, leaving a smear of shadow. */
    @Override
    protected void onDodge(DamageSource source) {
        Entity from = source.getEntity() != null ? source.getEntity() : source.getDirectEntity();
        Vec3 away = from != null ? position().subtract(from.position()).multiply(1, 0, 1) : Vec3.ZERO;
        if (away.lengthSqr() < 1.0E-4) {
            away = Vec3.directionFromRotation(0, getYRot()).scale(-1);
        }
        away = away.normalize();
        Vec3 side = new Vec3(-away.z, 0, away.x).scale(random.nextBoolean() ? 1 : -1);
        Vec3 from0 = position();
        for (double d : new double[] {2.0, 1.3}) {
            for (Vec3 dir : new Vec3[] {side, side.scale(-1)}) {
                Vec3 to = from0.add(dir.scale(d)).add(away.scale(.5));
                AABB box = getBoundingBox().move(to.subtract(from0));
                if (level().noCollision(this, box) && !level().containsAnyLiquid(box) && !level().noCollision(this, box.move(0, -.6, 0))) {
                    smear(from0);
                    teleportTo(to.x, to.y, to.z);
                    smear(to);
                    playSound(ModSounds.UMBRELIN_DODGE.get(), 1, .9f + random.nextFloat() * .2f);
                    return;
                }
            }
        }
        smear(from0);
        playSound(ModSounds.UMBRELIN_DODGE.get(), 1, 1.1f);
    }

    /** A smear of violet shadow where its body stands. */
    protected void smear(Vec3 at) {
        SpellUtil.particles(level(), SHADOW, at.x, at.y + getBbHeight() * .5, at.z, 14, .3, getBbHeight() * .3, .3, .02);
        SpellUtil.particles(level(), ParticleTypes.REVERSE_PORTAL, at.x, at.y + getBbHeight() * .5, at.z, 10, .3, .5, .3, .05);
    }

    /** Its enemies within {@code reach} blocks of its body (the gap between the bodies), and within {@code halfAngle} degrees of where it faces. */
    protected List<LivingEntity> inArc(double reach, double halfAngle) {
        Vec3 look = Vec3.directionFromRotation(0, getYRot());
        List<LivingEntity> out = new ArrayList<>();
        Vec3 mid = position().add(0, getBbHeight() * .5, 0);
        for (LivingEntity e : SpellUtil.enemiesAround(level(), mid, reach + getBbWidth() + 1.5, this, x -> true)) {
            Vec3 d = e.position().subtract(position()).multiply(1, 0, 1);
            double gap = Math.max(0, d.length() - (e.getBbWidth() + getBbWidth()) / 2);
            if (gap > reach || Math.abs(e.getY() - getY()) > getBbHeight()) {
                continue;
            }
            if (d.lengthSqr() > 1.0E-4 && Math.toDegrees(Math.acos(Mth.clamp(d.normalize().dot(look), -1, 1))) > halfAngle) {
                continue;
            }
            out.add(e);
        }
        return out;
    }

    /** Its attack damage times {@code k}. */
    protected float damage(float k) {
        return (float) getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * k;
    }

    /** A flat ring of shadow particles round {@code at}. */
    protected void ring(Vec3 at, double radius, int count) {
        for (int i = 0; i < count; i++) {
            double a = i * Math.PI * 2 / count;
            SpellUtil.particles(level(), SHADOW, at.x + Math.cos(a) * radius, at.y + .15, at.z + Math.sin(a) * radius, 1, .05, .05, .05, 0);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.UMBRELIN_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.UMBRELIN_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.UMBRELIN_DEATH.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }
}
