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

    /** Its fall plays this long, then it melts into smoke over {@link #DISSOLVE_TICKS} ticks and is gone. */
    public static final int DISSOLVE_FROM = 34;
    public static final int DISSOLVE_TICKS = 12;

    @Override
    protected int deathTicks() {
        return DISSOLVE_FROM + DISSOLVE_TICKS;
    }

    /** How far it has melted into smoke (0 to 1) once dead, for the renderer. */
    public float dissolved(float partial) {
        return deathTime <= 0 ? 0 : Mth.clamp((deathTime + partial - DISSOLVE_FROM) / DISSOLVE_TICKS, 0, 1);
    }

    /** Dead, it smokes as it falls, then pours out in smoke as it melts away (client). */
    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide || !isDeadOrDying()) {
            return;
        }
        double w = getBbWidth() * .6, h = getBbHeight();
        if (deathTime < DISSOLVE_FROM) {
            if (deathTime % 3 == 0) {
                level().addParticle(SHADOW_DARK, getX() + (random.nextDouble() - .5) * w, getY() + random.nextDouble() * h * .7,
                        getZ() + (random.nextDouble() - .5) * w, 0, .03, 0);
            }
            return;
        }
        float melt = dissolved(0);
        int n = 4 + (int) (melt * 6);
        for (int i = 0; i < n; i++) {
            double x = getX() + (random.nextDouble() - .5) * w * 2, y = getY() + random.nextDouble() * h * (1 - melt * .7),
                    z = getZ() + (random.nextDouble() - .5) * w * 2;
            level().addParticle(i % 3 == 0 ? ParticleTypes.LARGE_SMOKE : SHADOW_DARK, x, y, z,
                    (random.nextDouble() - .5) * .04, .04 + random.nextDouble() * .05, (random.nextDouble() - .5) * .04);
            if (i % 4 == 0) {
                level().addParticle(SHADOW, x, y, z, 0, .06, 0);
            }
        }
    }

    /** It goes in a last burst of dark smoke, not the game's white puff. */
    @Override
    public void handleEntityEvent(byte id) {
        if (id == 60) {
            double w = getBbWidth(), h = getBbHeight() * .5;
            for (int i = 0; i < 24; i++) {
                level().addParticle(i % 2 == 0 ? ParticleTypes.LARGE_SMOKE : SHADOW_DARK, getX() + (random.nextDouble() - .5) * w * 2,
                        getY() + random.nextDouble() * h, getZ() + (random.nextDouble() - .5) * w * 2,
                        (random.nextDouble() - .5) * .08, .05 + random.nextDouble() * .06, (random.nextDouble() - .5) * .08);
            }
            return;
        }
        super.handleEntityEvent(id);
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
