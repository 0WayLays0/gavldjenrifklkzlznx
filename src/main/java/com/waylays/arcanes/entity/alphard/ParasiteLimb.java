package com.waylays.arcanes.entity.alphard;

import com.waylays.arcanes.entity.errethys.ManaSummon;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Alphard's Parasite Limb: an appendage of flesh and bone pushed up out of the ground, rooted where it came up. It
 * turns towards what its summoner fights (and the monsters near it), and every second and a half lashes out at it,
 * one of three ways: it strikes, it seizes (drawn in and held), or it flings it away. When its time is up it sinks
 * back into the ground.
 */
public class ParasiteLimb extends ManaSummon {
    /** How long it takes to come up, how far it reaches, how often it acts. */
    public static final int RISE = 16, EVERY = 30;
    public static final double REACH = 5.5;

    /** What it did last: 0 struck, 1 seized, 2 flung. */
    private static final EntityDataAccessor<Integer> DATA_ACTION = SynchedEntityData.defineId(ParasiteLimb.class, EntityDataSerializers.INT);
    /** The tick it did it, and at whom. */
    private static final EntityDataAccessor<Integer> DATA_ACTION_TICK = SynchedEntityData.defineId(ParasiteLimb.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_VICTIM = SynchedEntityData.defineId(ParasiteLimb.class, EntityDataSerializers.INT);

    private int cooldown = 20;
    private int holding = -1, holdUntil;

    public ParasiteLimb(EntityType<? extends ParasiteLimb> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ACTION, 0);
        builder.define(DATA_ACTION_TICK, -100);
        builder.define(DATA_VICTIM, -1);
    }

    public int action() {
        return this.entityData.get(DATA_ACTION);
    }

    public int actionTick() {
        return this.entityData.get(DATA_ACTION_TICK);
    }

    @Nullable
    public Entity victim() {
        int id = this.entityData.get(DATA_VICTIM);
        return id >= 0 ? level().getEntity(id) : null;
    }

    @Override
    public AbstractSpell getSummoningSpell() {
        return ModSpells.PARASITE_LIMB.get();
    }

    @Override
    protected void registerMoveGoals() {
        // Rooted where it came up: it does not walk
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(double x, double y, double z) {
    }

    /** What it lashes out at: what its summoner fights, else the nearest monster within its reach. */
    @Nullable
    private LivingEntity prey() {
        LivingEntity t = getTarget();
        if (t != null && t.isAlive() && t.distanceTo(this) <= REACH) {
            return t;
        }
        LivingEntity owner = getSummoner();
        LivingEntity best = null;
        double bestD = REACH;
        for (LivingEntity e : SpellUtil.enemiesAround(level(), position().add(0, 1, 0), REACH, owner, e -> e != this && e instanceof Enemy && !(e instanceof AlphardHeart))) {
            double d = e.distanceTo(this);
            if (d < bestD) {
                bestD = d;
                best = e;
            }
        }
        return best;
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        if (level().isClientSide || !(level() instanceof ServerLevel level) || tickCount < RISE) {
            return;
        }
        // The one seized is held against it a moment
        if (holding >= 0) {
            Entity held = level.getEntity(holding);
            if (held instanceof LivingEntity h && h.isAlive() && tickCount < holdUntil) {
                Vec3 at = position().add(0, 1.2, 0);
                Vec3 pull = at.subtract(h.position()).scale(.25);
                h.setDeltaMovement(pull.x, Math.max(-.1, pull.y), pull.z);
                h.hurtMarked = true;
                h.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 4, false, false, true));
            } else {
                holding = -1;
            }
        }
        if (--cooldown > 0) {
            return;
        }
        LivingEntity prey = prey();
        if (prey == null) {
            return;
        }
        cooldown = EVERY;
        int what = random.nextInt(3);
        this.entityData.set(DATA_ACTION, what);
        this.entityData.set(DATA_ACTION_TICK, tickCount);
        this.entityData.set(DATA_VICTIM, prey.getId());
        getLookControl().setLookAt(prey);
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        DamageSource src = getSummoner() != null ? SpellUtil.damageSource(getSummoningSpell(), this, getSummoner()) : level.damageSources().mobAttack(this);
        Vec3 away = prey.position().subtract(position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : away.normalize();
        switch (what) {
            case 0 -> {
                DamageSources.applyDamage(prey, damage, src);
                prey.setDeltaMovement(prey.getDeltaMovement().add(away.scale(.4)).add(0, .2, 0));
                playSound(SoundEvents.SLIME_ATTACK, 1.2f, .5f);
            }
            case 1 -> {
                DamageSources.applyDamage(prey, damage * .6f, src);
                holding = prey.getId();
                holdUntil = tickCount + 24;
                playSound(SoundEvents.SLIME_SQUISH, 1.4f, .5f);
            }
            default -> {
                DamageSources.applyDamage(prey, damage * .7f, src);
                prey.setDeltaMovement(away.scale(1.3).add(0, .9, 0));
                playSound(SoundEvents.RAVAGER_ATTACK, .8f, 1.3f);
            }
        }
        prey.hurtMarked = true;
        level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, prey.getX(), prey.getY() + prey.getBbHeight() * .5, prey.getZ(), 3, .2, .2, .2, .1);
    }

    @Override
    protected void sparkle() {
        if (random.nextInt(8) == 0) {
            level().addParticle(ParticleTypes.SCULK_CHARGE_POP, getRandomX(.6), getY() + random.nextDouble() * 2.5, getRandomZ(.6), 0, .01, 0);
        }
    }

    @Override
    protected void dissolveFx() {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, getX(), getY() + 1, getZ(), 30, .4, .8, .4, .05);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.SLIME_BLOCK_BREAK, getSoundSource(), 1.2f, .5f);
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SLIME_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SLIME_DEATH;
    }
}
