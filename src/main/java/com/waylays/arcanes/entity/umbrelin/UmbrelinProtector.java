package com.waylays.arcanes.entity.umbrelin;

import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.spells.SpellUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The Umbrelin Protector: a hooded spectre of violet shadow, gliding a hand above the ground with a crescent blade of
 * violet flame along each forearm. A smoke of shadow rises off its shoulders. Stronger than the Fighter (more health, armour and weight behind its blows), slow,
 * and harder still to touch (it blinks aside from nearly half the blows aimed at it). Its moves: both blades brought
 * down crosswise, a whirl of both blades all round it, a hand of shadow seizing its prey from afar and dragging it in,
 * a ward of shadow on itself and the Umbrelins round it, and a burst of violet flame all round. It takes no fall damage.
 */
public class UmbrelinProtector extends UmbrelinMob {
    public static final List<MoveDef> MOVES = List.of(
            new MoveDef("REAP", 12, 11, 12, 50, 0, 2.4, 10, Role.MELEE),
            new MoveDef("WHIRL", 10, 18, 12, 100, 0, 2.0, 7, Role.AREA),
            new MoveDef("GRASP", 10, 16, 10, 140, 3, 12, 7, Role.CLOSER),
            new MoveDef("WARD", 8, 16, 10, 300, 0, 99, 5, Role.SUPPORT),
            new MoveDef("NOVA", 18, 14, 16, 200, 0, 3.5, 6, Role.AREA));
    /** Ticks into each blow where it lands. */
    public static final int REAP_HIT = 3, WHIRL_HIT_1 = 6, WHIRL_HIT_2 = 12, GRASP_HIT = 3, GRASP_PULL_END = 10, WARD_AT = 4, NOVA_HIT = 3;
    /** How far the hand of shadow reaches. */
    public static final double GRASP_REACH = 14;

    /** The smoke of shadow off its shoulders. */
    private static final DustParticleOptions SMOKE = new DustParticleOptions(new Vector3f(.26f, .12f, .4f), 1.7f);

    @Nullable
    private LivingEntity grasped;

    public UmbrelinProtector(EntityType<? extends UmbrelinProtector> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 110)
                .add(Attributes.ARMOR, 14)
                .add(Attributes.ARMOR_TOUGHNESS, 6)
                .add(Attributes.MOVEMENT_SPEED, .18)
                .add(Attributes.ATTACK_DAMAGE, 9)
                .add(Attributes.ATTACK_KNOCKBACK, .6)
                .add(Attributes.KNOCKBACK_RESISTANCE, .8)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected List<MoveDef> baseMoves() {
        return MOVES;
    }

    @Override
    protected double baseDodge() {
        return .45;
    }

    @Override
    public double preferredGap() {
        return 1.6;
    }

    @Override
    protected boolean canStart(MoveDef move, LivingEntity target) {
        if (move.id().equals("GRASP")) {
            return distanceTo(target) <= GRASP_REACH && hasLineOfSight(target);
        }
        return true;
    }

    @Override
    protected boolean turnsDuringBlow(MoveDef move) {
        return !move.id().equals("WHIRL");
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** A smoke of shadow rising off its shoulders, seen by the client: dark violet wisps and a little grey smoke. */
    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide || !isAlive() || isInvisible()) {
            return;
        }
        float yaw = yBodyRot * Mth.DEG_TO_RAD;
        double lx = Mth.cos(yaw), lz = Mth.sin(yaw);
        double scale = getScale();
        double up = 1.78 * scale;
        for (int side = -1; side <= 1; side += 2) {
            double x = getX() + lx * .33 * side * scale, z = getZ() + lz * .33 * side * scale;
            if (random.nextFloat() < .6f) {
                level().addParticle(SMOKE, x + (random.nextDouble() - .5) * .2, getY() + up + random.nextDouble() * .15,
                        z + (random.nextDouble() - .5) * .2, 0, .035, 0);
            }
            if ((tickCount + side) % 4 == 0) {
                level().addParticle(ParticleTypes.SMOKE, x, getY() + up + .1, z, (random.nextDouble() - .5) * .01, .03, (random.nextDouble() - .5) * .01);
            }
        }
    }

    @Override
    protected void onExecuteTick(MoveDef move, int tick, LivingEntity target, boolean targetThere) {
        switch (move.id()) {
            case "REAP" -> {
                if (tick == REAP_HIT) {
                    for (LivingEntity e : inArc(3.2, 60)) {
                        strike(e, damage(1.3f), .5);
                    }
                    Vec3 look = Vec3.directionFromRotation(0, getYRot());
                    SpellUtil.particles(level(), SHADOW, getX() + look.x * 1.8, getY() + 1, getZ() + look.z * 1.8, 16, .6, .5, .6, .02);
                    playSound(SoundEvents.PLAYER_ATTACK_STRONG, 1, .6f);
                }
            }
            case "WHIRL" -> {
                if (tick == WHIRL_HIT_1 || tick == WHIRL_HIT_2) {
                    for (LivingEntity e : SpellUtil.enemiesAround(level(), position().add(0, 1, 0), 3.4, this, x -> true)) {
                        strike(e, damage(.8f), .5);
                    }
                    ring(position(), 2.4, 20);
                    playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.1f, .6f);
                }
            }
            case "GRASP" -> grasp(tick, target, targetThere);
            case "WARD" -> {
                if (tick == WARD_AT) {
                    for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8),
                            x -> x.isAlive() && (x == this || x instanceof UmbrelinMob))) {
                        e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1), this);
                        e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 0), this);
                        SpellUtil.particles(level(), SHADOW, e.getX(), e.getY() + e.getBbHeight() * .5, e.getZ(), 18, .5, e.getBbHeight() * .4, .5, .02);
                    }
                    ring(position(), 1.6, 18);
                    playSound(SoundEvents.BEACON_POWER_SELECT, 1, .7f);
                }
            }
            case "NOVA" -> {
                if (tick == NOVA_HIT) {
                    for (LivingEntity e : SpellUtil.enemiesAround(level(), position().add(0, 1, 0), 4.5, this, x -> true)) {
                        if (strike(e, damage(1.4f), 1.0)) {
                            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0), this);
                        }
                    }
                    ring(position(), 1.5, 16);
                    ring(position(), 3.0, 28);
                    ring(position(), 4.3, 36);
                    SpellUtil.particles(level(), ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 1.2, getZ(), 30, 1.6, .6, 1.6, .06);
                    playSound(ModSounds.UMBRELIN_ROAR.get(), 1.2f, .8f);
                }
            }
            default -> {}
        }
    }

    /** The hand of shadow: seizes its prey at a distance, then drags it in until it stands before the blades. */
    private void grasp(int tick, LivingEntity target, boolean targetThere) {
        if (tick == GRASP_HIT) {
            grasped = null;
            if (targetThere && distanceTo(target) <= GRASP_REACH && hasLineOfSight(target)) {
                if (strike(target, damage(.5f), 0)) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1), this);
                }
                grasped = target;
                playSound(SoundEvents.EVOKER_CAST_SPELL, 1, .6f);
            }
        }
        LivingEntity g = grasped;
        if (g != null && tick > GRASP_HIT && tick <= GRASP_PULL_END) {
            if (!g.isAlive() || g.level() != level() || gap(g) < 1.0) {
                grasped = null;
                return;
            }
            Vec3 d = position().subtract(g.position()).multiply(1, 0, 1);
            Vec3 pull = d.lengthSqr() < 1.0E-4 ? Vec3.ZERO : d.normalize().scale(Math.min(.7, .2 + d.length() * .08));
            g.setDeltaMovement(pull.x, Math.max(g.getDeltaMovement().y, .08), pull.z);
            g.hurtMarked = true;
            Vec3 mid = g.position().add(0, g.getBbHeight() * .5, 0);
            Vec3 hand = position().add(0, 1.4, 0);
            for (int i = 1; i < 6; i++) {
                Vec3 p = hand.lerp(mid, i / 6.0);
                SpellUtil.particles(level(), SHADOW_DARK, p.x, p.y, p.z, 1, .05, .05, .05, 0);
            }
        }
        if (tick > GRASP_PULL_END) {
            grasped = null;
        }
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * .75f;
    }
}
